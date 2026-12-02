package br.com.estoke.estoke_api.dto;

import java.time.LocalDateTime;

public record ConfiguracaoResponse(
        Long id,
        String chave,
        String valor,
        String descricao,
        boolean ativo,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm) {
}
