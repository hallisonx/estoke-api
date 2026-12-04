package br.com.estoke.estoke_api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ContaReceberResponse(
        Long vendaId, String numero, Long clienteId, String clienteNome, LocalDate dataVenda,
        BigDecimal valorTotal, BigDecimal valorPago, BigDecimal valorPendente) {
}
