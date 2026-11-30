package com.example.eacess.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Frete simulado e vinculado a um agendamento (UC05).
 */
@Entity
@Table(name = "fretes")
public class Frete {

    /** Identificador do frete. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    /** Peso da carga, em kg. */
    @Column(nullable = false)
    private Double peso;

    /** Dimensão da carga no formato "C x L x A", em metros. */
    @Column(nullable = false)
    private String dimensao;

    /** Distância do transporte, em km. */
    @Column(nullable = false)
    private Double distancia;

    /** Valor estimado do frete, em R$. */
    @Column(nullable = false)
    private Double valor;

    /**
     * Devolve o identificador.
     *
     * @return o identificador do frete
     */
    public int getId() {
        return id;
    }

    /**
     * Define o identificador.
     *
     * @param novoId o identificador do frete
     */
    public void setId(final int novoId) {
        this.id = novoId;
    }

    /**
     * Devolve o peso.
     *
     * @return o peso, em kg
     */
    public Double getPeso() {
        return peso;
    }

    /**
     * Define o peso.
     *
     * @param novoPeso o peso, em kg
     */
    public void setPeso(final Double novoPeso) {
        this.peso = novoPeso;
    }

    /**
     * Devolve a distância.
     *
     * @return a distância, em km
     */
    public Double getDistancia() {
        return distancia;
    }

    /**
     * Define a distância.
     *
     * @param novaDistancia a distância, em km
     */
    public void setDistancia(final Double novaDistancia) {
        this.distancia = novaDistancia;
    }

    /**
     * Devolve a dimensão.
     *
     * @return a dimensão "C x L x A", em metros
     */
    public String getDimensao() {
        return dimensao;
    }

    /**
     * Define a dimensão.
     *
     * @param novaDimensao a dimensão "C x L x A", em metros
     */
    public void setDimensao(final String novaDimensao) {
        this.dimensao = novaDimensao;
    }

    /**
     * Devolve o valor.
     *
     * @return o valor estimado, em R$
     */
    public Double getValor() {
        return valor;
    }

    /**
     * Define o valor.
     *
     * @param novoValor o valor estimado, em R$
     */
    public void setValor(final Double novoValor) {
        this.valor = novoValor;
    }
}
