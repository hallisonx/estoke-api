package br.com.estoke.estoke_api.dto;

public record ConfiguracaoRequest(
        String chave,
        String valor,
        String descricao,
        Boolean ativo) {
}
