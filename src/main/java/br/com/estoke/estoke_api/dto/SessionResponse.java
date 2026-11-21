package br.com.estoke.estoke_api.dto;

import java.time.Instant;

public record SessionResponse(boolean valida, String login, Instant expiraEm) {
}
