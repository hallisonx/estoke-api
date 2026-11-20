package br.com.estoke.estoke_api.dto;

public record LoginRequest(
        String login,
        String senha) {
}
