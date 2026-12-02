package br.com.estoke.estoke_api.dto;

import br.com.estoke.estoke_api.entity.Papel;

public record UsuarioResponse(Long id, String nome, String login, Papel papel, boolean ativo) {
}
