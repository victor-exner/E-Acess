package com.example.eacess.controller;

import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.eacess.model.Agendamento;
import com.example.eacess.model.Frete;
import com.example.eacess.service.FreteService;

/**
 * Rotas do UC05 - Simular Frete.
 */
@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class FreteController {

    /** Serviço com as regras do frete. */
    @Autowired
    private FreteService freteService;

    /**
     * Simula o frete sem gravar nada.
     * POST: http://localhost:8080/fretes/simular
     *
     * @param dados peso, distância e dimensão informados
     * @return 200 com o valor calculado ou 400 com os erros
     */
    @PostMapping("/fretes/simular")
    public ResponseEntity<Map<String, Object>> simular(
            @RequestBody final Frete dados) {
        return responder(freteService.simular(dados));
    }

    /**
     * Vincula (ou substitui) o frete de um agendamento.
     * PUT: http://localhost:8080/agendamentos/1/frete
     *
     * @param id identificador do agendamento
     * @param dados peso, distância e dimensão informados
     * @return 200 com o agendamento, 400 com os erros ou 404
     */
    @PutMapping("/agendamentos/{id}/frete")
    public ResponseEntity<?> vincular(@PathVariable final int id,
                                      @RequestBody final Frete dados) {
        Optional<Agendamento> agendamento =
            freteService.buscarAgendamento(id);

        if (agendamento.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> resultado =
            freteService.vincularAoAgendamento(agendamento.get(), dados);
        if (resultado.containsKey("erros")) {
            return ResponseEntity.badRequest().body(resultado);
        }
        return ResponseEntity.ok(resultado.get("agendamento"));
    }

    /**
     * Erro de validação vira 400; sucesso vira 200.
     *
     * @param resultado resposta do serviço
     * @return a resposta HTTP
     */
    private ResponseEntity<Map<String, Object>> responder(
            final Map<String, Object> resultado) {
        if (resultado.containsKey("erros")) {
            return ResponseEntity.badRequest().body(resultado);
        }
        return ResponseEntity.ok(resultado);
    }
}
