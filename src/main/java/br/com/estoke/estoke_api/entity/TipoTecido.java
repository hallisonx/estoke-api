package br.com.estoke.estoke_api.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum TipoTecido {
    ALFAIATARIA("Alfaiataria"),
    CREPE("Crepe"),
    GORGURAO("Gorgurão"),
    LINHO("Linho"),
    LYCRA("Lycra"),
    MALHA("Malha"),
    OUTROS("Outros"),
    TECNOLOGICO("Tecnológico");

    private final String valor;

    TipoTecido(String valor) {
        this.valor = valor;
    }

    @JsonValue
    public String getValor() {
        return valor;
    }

    @JsonCreator
    public static TipoTecido deValor(String valor) {
        for (TipoTecido tipo : values()) {
            if (tipo.valor.equals(valor)) {
                return tipo;
            }
        }
        throw new IllegalArgumentException("Tipo de tecido inválido: " + valor);
    }
}
