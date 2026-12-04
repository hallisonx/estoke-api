package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.dto.ContaReceberResponse;
import br.com.estoke.estoke_api.entity.PagamentoEntity;
import br.com.estoke.estoke_api.entity.StatusPagamento;
import br.com.estoke.estoke_api.entity.StatusVenda;
import br.com.estoke.estoke_api.repository.VendaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ContaReceberService {

    private final VendaRepository vendas;

    public ContaReceberService(VendaRepository vendas) {
        this.vendas = vendas;
    }

    /** Vendas finalizadas cujo total ainda não foi totalmente pago. */
    @Transactional(readOnly = true)
    public List<ContaReceberResponse> listar() {
        return vendas.findByStatusOrderByDataVendaAscIdAsc(StatusVenda.FINALIZADA).stream()
                .map(venda -> {
                    BigDecimal pago = venda.getPagamentos().stream()
                            .filter(pagamento -> pagamento.getStatus() == StatusPagamento.PAGO)
                            .map(PagamentoEntity::getValor)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new ContaReceberResponse(venda.getId(), String.valueOf(venda.getId()),
                            venda.getClienteId(), venda.getClienteNome(), venda.getDataVenda(),
                            venda.getValorTotal(), pago, venda.getValorTotal().subtract(pago));
                })
                .filter(conta -> conta.valorPendente().signum() > 0)
                .toList();
    }
}
