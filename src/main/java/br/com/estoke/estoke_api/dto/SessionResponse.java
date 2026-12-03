package br.com.estoke.estoke_api.dto;

import java.time.Instant;
import br.com.estoke.estoke_api.entity.Papel;

public record SessionResponse(boolean valida, String login, String nome, Papel papel, Instant expiraEm) {
}
