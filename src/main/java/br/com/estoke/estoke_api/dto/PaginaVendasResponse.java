package br.com.estoke.estoke_api.dto;

import java.util.List;

public record PaginaVendasResponse(List<VendaResponse> content, int number, int totalPages, long totalElements) {
}
