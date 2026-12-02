package br.com.estoke.estoke_api.dto;

import br.com.estoke.estoke_api.entity.Papel;

public record UsuarioRequest(
        String nome,
        String login,
        String senha,
        Papel papel,
        Boolean ativo) {
}
