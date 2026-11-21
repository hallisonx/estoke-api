package br.com.estoke.estoke_api.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {
}
