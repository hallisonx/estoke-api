package br.com.estoke.estoke_api.dto;

import br.com.estoke.estoke_api.entity.FormaPagamento;
import br.com.estoke.estoke_api.entity.StatusPagamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record VendaRequest(
        Long clienteId,
        LocalDate dataVenda,
        List<Item> itens,
        BigDecimal desconto,
        List<Pagamento> pagamentos,
        String observacao) {
    public record Item(Long produtoId, Integer quantidade, BigDecimal desconto) {}
    public record Pagamento(FormaPagamento formaPagamento, BigDecimal valor,
                            LocalDate dataPagamento, StatusPagamento status) {}
}
