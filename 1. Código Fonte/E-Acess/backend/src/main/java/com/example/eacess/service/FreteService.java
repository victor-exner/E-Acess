package com.example.eacess.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.eacess.model.Agendamento;
import com.example.eacess.model.Frete;
import com.example.eacess.repository.AgendamentoRepository;
import com.example.eacess.repository.FreteRepository;

/**
 * UC05 - Simular Frete.
 *
 * <p>Toda validação, tratamento de erro e conversão de dados fica aqui.
 * Quando algo dá errado, os métodos devolvem um Map com:
 * "mensagem" (texto para exibir) e "erros" (erro de cada campo).</p>
 *
 * <p>Fórmula [RN04]:</p>
 * <ul>
 *   <li>volume = comprimento x largura x altura (m³)</li>
 *   <li>pesoCubado = volume x fatorCubagem (kg)</li>
 *   <li>pesoTaxavel = maior valor entre peso real e peso cubado (kg)</li>
 *   <li>valor = pesoTaxavel x tarifaPorKg + distancia x tarifaPorKm</li>
 *   <li>se valor &lt; valorMinimo, cobra-se o valor mínimo</li>
 * </ul>
 */
@Service
public class FreteService {

    // ===== Parâmetros do cálculo do frete [RN04] =====
    // Valores fixos: para mudar, altere aqui e reinicie o sistema.

    /** Tarifa por quilo, em R$. */
    private static final BigDecimal TARIFA_POR_KG = new BigDecimal("0.15");

    /** Tarifa por quilômetro, em R$. */
    private static final BigDecimal TARIFA_POR_KM = new BigDecimal("2.50");

    /** Fator de cubagem, em kg por m³. */
    private static final BigDecimal FATOR_CUBAGEM = new BigDecimal("200");

    /** Valor mínimo do frete, em R$. */
    private static final BigDecimal VALOR_MINIMO = new BigDecimal("150.00");

    /** Separadores aceitos na dimensão "C x L x A". */
    private static final String SEPARADOR_DIMENSAO = "[xX×*]";

    /** Quantidade de medidas da dimensão: comprimento, largura e altura. */
    private static final int QTD_MEDIDAS = 3;

    /** Casas decimais de peso, distância e valores em reais. */
    private static final int ESCALA_VALOR = 2;

    /** Casas decimais do volume, em m³. */
    private static final int ESCALA_VOLUME = 3;

    /** Resposta de lerDimensao quando a dimensão é inválida. */
    private static final BigDecimal[] SEM_MEDIDAS = new BigDecimal[0];

    /** Mensagem do formato esperado para a dimensão [RN03]. */
    private static final String MSG_FORMATO_DIMENSAO =
        "A dimensão deve estar no formato C x L x A (em metros). "
        + "Ex.: 2,0 x 1,5 x 1,8";

    /** Repositório dos fretes. */
    @Autowired
    private FreteRepository freteRepository;

    /** Repositório dos agendamentos. */
    @Autowired
    private AgendamentoRepository agendamentoRepository;

    /**
     * Simula o frete sem gravar nada (passos 3 e 4) [RN07].
     *
     * @param dados peso, distância e dimensão informados
     * @return o resultado do cálculo ou os erros de validação
     */
    public Map<String, Object> simular(final Frete dados) {
        Map<String, String> erros = new LinkedHashMap<>();
        BigDecimal[] medidas = validar(dados, erros);
        if (!erros.isEmpty()) {
            return respostaDeErro(erros);
        }

        return calcular(dados, medidas);
    }

    /**
     * Busca o agendamento ao qual o frete será vinculado.
     *
     * @param id identificador do agendamento
     * @return o agendamento, se existir
     */
    public Optional<Agendamento> buscarAgendamento(final int id) {
        return agendamentoRepository.findById(id);
    }

    /**
     * Vincula (ou substitui) o frete do agendamento (passos 5 e 6) [RN05].
     *
     * @param agendamento agendamento que recebe o frete
     * @param dados peso, distância e dimensão informados
     * @return o agendamento atualizado ou os erros de validação
     */
    @Transactional
    public Map<String, Object> vincularAoAgendamento(
            final Agendamento agendamento, final Frete dados) {
        // O valor é sempre recalculado aqui;
        // o valor enviado pela tela é ignorado
        Map<String, Object> simulacao = simular(dados);
        if (simulacao.containsKey("erros")) {
            return simulacao;
        }

        Frete frete = new Frete();
        frete.setPeso(dados.getPeso());
        frete.setDistancia(dados.getDistancia());
        frete.setDimensao((String) simulacao.get("dimensao"));
        frete.setValor(((BigDecimal) simulacao.get("valor")).doubleValue());

        // RN05 - o novo frete substitui o anterior
        // (orphanRemoval na entidade Agendamento apaga o antigo)
        agendamento.setFrete(freteRepository.save(frete));

        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("mensagem", "Frete vinculado ao agendamento!");
        resposta.put("agendamento", agendamentoRepository.save(agendamento));
        return resposta;
    }

    // ===== Validação [RN01, RN02, RN03] =====

    /**
     * Preenche "erros" com os problemas encontrados.
     *
     * @param dados peso, distância e dimensão informados
     * @param erros mapa que recebe o erro de cada campo
     * @return as medidas [comprimento, largura, altura] convertidas,
     *         ou um array vazio se forem inválidas
     */
    BigDecimal[] validar(final Frete dados, final Map<String, String> erros) {
        Frete frete = dados;
        if (frete == null) {
            frete = new Frete();
        }

        // RN01 + RN02 - peso (kg) e distância (km)
        validarPositivoDuasCasas(erros, "peso", frete.getPeso(),
            "O peso", "obrigatório");
        validarPositivoDuasCasas(erros, "distancia", frete.getDistancia(),
            "A distância", "obrigatória");

        // RN01 + RN03 - dimensão "C x L x A" (m)
        return lerDimensao(frete.getDimensao(), erros);
    }

    /**
     * Converte "2,0 x 1,5 x 1,8" em três números, validando cada medida.
     *
     * @param dimensao texto informado
     * @param erros mapa que recebe o erro de cada campo
     * @return as três medidas ou um array vazio se forem inválidas
     */
    private BigDecimal[] lerDimensao(final String dimensao,
                                     final Map<String, String> erros) {
        if (dimensao == null || dimensao.isBlank()) {
            erros.put("dimensao", "A dimensão é obrigatória");
            return SEM_MEDIDAS;
        }

        String[] partes = dimensao.trim().split(SEPARADOR_DIMENSAO, -1);
        if (partes.length != QTD_MEDIDAS) {
            erros.put("dimensao", MSG_FORMATO_DIMENSAO);
            return SEM_MEDIDAS;
        }

        String[][] campos = {
            {"comprimento", "O comprimento", "obrigatório"},
            {"largura", "A largura", "obrigatória"},
            {"altura", "A altura", "obrigatória"},
        };
        BigDecimal[] medidas = new BigDecimal[QTD_MEDIDAS];
        boolean valido = true;

        for (int i = 0; i < QTD_MEDIDAS; i++) {
            String campo = campos[i][0];
            String nome = campos[i][1];
            String texto = partes[i].trim();

            if (texto.isEmpty()) {
                erros.put(campo, nome + " é " + campos[i][2]);
                valido = false;
                continue;
            }
            try {
                medidas[i] = new BigDecimal(texto.replace(',', '.'));
            } catch (NumberFormatException e) {
                erros.put(campo, "Informe um número válido");
                valido = false;
                continue;
            }
            if (medidas[i].signum() <= 0) {
                erros.put(campo, nome + " deve ser maior que zero");
                valido = false;
            }
        }
        return valido ? medidas : SEM_MEDIDAS;
    }

    // ===== Cálculo [RN04] e formatação [RN06] =====

    /**
     * Calcula o valor do frete [RN04].
     *
     * @param dados peso e distância já validados
     * @param medidas comprimento, largura e altura já validados
     * @return o valor e os valores intermediários do cálculo
     */
    Map<String, Object> calcular(final Frete dados,
                                 final BigDecimal[] medidas) {
        if (medidas == null || medidas.length != QTD_MEDIDAS) {
            throw new IllegalArgumentException(
                "Medidas inválidas: valide os dados antes de calcular");
        }
        BigDecimal peso = BigDecimal.valueOf(dados.getPeso())
            .setScale(ESCALA_VALOR, RoundingMode.HALF_UP);
        BigDecimal distancia = BigDecimal.valueOf(dados.getDistancia())
            .setScale(ESCALA_VALOR, RoundingMode.HALF_UP);

        BigDecimal volume = medidas[0].multiply(medidas[1])
            .multiply(medidas[2])
            .setScale(ESCALA_VOLUME, RoundingMode.HALF_UP);
        BigDecimal pesoCubado = volume.multiply(FATOR_CUBAGEM)
            .setScale(ESCALA_VALOR, RoundingMode.HALF_UP);
        BigDecimal pesoTaxavel = peso.max(pesoCubado);

        BigDecimal valor = pesoTaxavel.multiply(TARIFA_POR_KG)
            .add(distancia.multiply(TARIFA_POR_KM))
            .setScale(ESCALA_VALOR, RoundingMode.HALF_UP);

        boolean minimoAplicado = valor.compareTo(VALOR_MINIMO) < 0;
        if (minimoAplicado) {
            valor = VALOR_MINIMO;
        }

        // Os valores intermediários mostram ao usuário como o valor
        // foi calculado
        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("peso", peso);
        resultado.put("distancia", distancia);
        resultado.put("dimensao", formatarDimensao(medidas));
        resultado.put("volume", volume);
        resultado.put("pesoCubado", pesoCubado);
        resultado.put("pesoTaxavel", pesoTaxavel);
        resultado.put("valor", valor);
        resultado.put("valorMinimoAplicado", minimoAplicado);
        return resultado;
    }

    // ===== Auxiliares =====

    /**
     * Monta a resposta de erro.
     *
     * @param erros erro de cada campo
     * @return mapa com a mensagem e os erros
     */
    private static Map<String, Object> respostaDeErro(
            final Map<String, String> erros) {
        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("mensagem", String.join("; ", erros.values()));
        resposta.put("erros", erros);
        return resposta;
    }

    /**
     * Obrigatório, maior que zero e com no máximo duas casas decimais.
     * [RN02]
     *
     * @param erros mapa que recebe o erro
     * @param campo nome do campo no mapa de erros
     * @param valor valor informado
     * @param nome nome do campo na mensagem
     * @param obrigatorio "obrigatório" ou "obrigatória"
     */
    private static void validarPositivoDuasCasas(
            final Map<String, String> erros, final String campo,
            final Double valor, final String nome,
            final String obrigatorio) {
        if (valor == null) {
            erros.put(campo, nome + " é " + obrigatorio);
        } else if (valor <= 0) {
            erros.put(campo, nome + " deve ser maior que zero");
        } else if (BigDecimal.valueOf(valor).stripTrailingZeros().scale()
                > ESCALA_VALOR) {
            erros.put(campo,
                nome + " deve ter no máximo duas casas decimais");
        }
    }

    /**
     * Grava a dimensão sempre no mesmo formato.
     * Ex.: 2,0 / 1.5 / 1,80 vira "2 x 1,5 x 1,8".
     *
     * @param medidas comprimento, largura e altura
     * @return a dimensão formatada
     */
    private static String formatarDimensao(final BigDecimal[] medidas) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < medidas.length; i++) {
            if (i > 0) {
                sb.append(" x ");
            }
            sb.append(medidas[i].stripTrailingZeros().toPlainString()
                .replace('.', ','));
        }
        return sb.toString();
    }
}
