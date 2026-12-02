package br.com.estoke.estoke_api.dto;

import br.com.estoke.estoke_api.entity.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record VendaResponse(
        Long id, String numero, Long clienteId, String clienteNome, LocalDate dataVenda,
        StatusVenda status, List<Item> itens, List<Pagamento> pagamentos,
        BigDecimal valorBruto, BigDecimal desconto, BigDecimal valorTotal,
        String observacao, List<Historico> historico) {
    public record Item(Long id, Long produtoId, String produtoNome, String codigoBarras,
                       Integer quantidade, BigDecimal valorUnitario, BigDecimal desconto,
                       BigDecimal valorTotal) {}
    public record Pagamento(Long id, FormaPagamento formaPagamento, BigDecimal valor,
                            LocalDate dataPagamento, StatusPagamento status) {}
    public record Historico(Long id, StatusVenda statusAnterior, StatusVenda statusNovo,
                            LocalDateTime dataAlteracao, String observacao) {}
}
