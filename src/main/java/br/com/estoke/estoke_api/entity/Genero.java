package br.com.estoke.estoke_api.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Genero {
    MASCULINO("Masculino"),
    FEMININO("Feminino");

    private final String valor;

    Genero(String valor) {
        this.valor = valor;
    }

    @JsonValue
    public String getValor() {
        return valor;
    }

    @JsonCreator
    public static Genero deValor(String valor) {
        for (Genero genero : values()) {
            if (genero.valor.equals(valor)) {
                return genero;
            }
        }
        throw new IllegalArgumentException("Gênero inválido: " + valor);
    }
}
