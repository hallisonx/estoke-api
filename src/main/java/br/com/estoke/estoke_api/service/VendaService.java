package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.dto.VendaRequest;
import br.com.estoke.estoke_api.dto.VendaResponse;
import br.com.estoke.estoke_api.entity.*;
import br.com.estoke.estoke_api.repository.ClienteRepository;
import br.com.estoke.estoke_api.repository.ProdutoRepository;
import br.com.estoke.estoke_api.repository.VendaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

@Service
public class VendaService {
    private static final BigDecimal MAXIMO = new BigDecimal("9999999999.99");
    private final VendaRepository vendas;
    private final ClienteRepository clientes;
    private final ProdutoRepository produtos;

    public VendaService(VendaRepository vendas, ClienteRepository clientes, ProdutoRepository produtos) {
        this.vendas = vendas;
        this.clientes = clientes;
        this.produtos = produtos;
    }

    @Transactional(readOnly = true)
    public Page<VendaResponse> listar(Long numero, String cliente, LocalDate inicio, LocalDate fim,
                                      StatusVenda status, int pagina, int tamanho) {
        if (pagina < 0 || tamanho < 1 || tamanho > 100 || (inicio != null && fim != null && inicio.isAfter(fim))) {
            throw new IllegalArgumentException("Filtros ou paginação inválidos.");
        }
        String nome = cliente == null || cliente.isBlank() ? null : cliente.trim();
        return vendas.consultar(numero, nome, inicio, fim, status,
                PageRequest.of(pagina, tamanho, Sort.by(Sort.Direction.DESC, "id"))).map(this::resposta);
    }

    @Transactional(readOnly = true)
    public VendaResponse buscar(Long id) {
        return resposta(obter(id));
    }

    @Transactional
    public VendaResponse criar(VendaRequest request) {
        VendaEntity venda = new VendaEntity();
        venda.setStatus(StatusVenda.RASCUNHO);
        atualizarDados(venda, request);
        registrarHistorico(venda, null, StatusVenda.RASCUNHO);
        return resposta(vendas.saveAndFlush(venda));
    }

    @Transactional
    public VendaResponse atualizar(Long id, VendaRequest request) {
        VendaEntity venda = obter(id);
        exigirStatus(venda, StatusVenda.RASCUNHO);
        atualizarDados(venda, request);
        return resposta(vendas.saveAndFlush(venda));
    }

    @Transactional
    public VendaResponse finalizar(Long id) {
        VendaEntity venda = obter(id);
        exigirStatus(venda, StatusVenda.RASCUNHO);
        if (venda.getItens().isEmpty()) {
            throw new IllegalArgumentException("A venda deve conter pelo menos um produto.");
        }
        ClienteEntity cliente = clientes.findById(venda.getClienteId())
                .orElseThrow(() -> new IllegalArgumentException("Cliente não encontrado."));
        if (!cliente.isAtivo()) {
            throw new IllegalArgumentException("O cliente da venda está inativo.");
        }
        for (ItemVendaEntity item : venda.getItens()) {
            if (produtos.baixarEstoque(item.getProdutoId(), item.getQuantidade()) != 1) {
                throw new IllegalArgumentException("Produto inativo ou estoque insuficiente: " + item.getProdutoNome() + ".");
            }
        }
        venda.setStatus(StatusVenda.FINALIZADA);
        registrarHistorico(venda, StatusVenda.RASCUNHO, StatusVenda.FINALIZADA);
        return resposta(vendas.saveAndFlush(venda));
    }

    @Transactional
    public VendaResponse cancelar(Long id) {
        VendaEntity venda = obter(id);
        if (venda.getStatus() == StatusVenda.CANCELADA) {
            throw new IllegalArgumentException("A venda já está cancelada.");
        }
        StatusVenda anterior = venda.getStatus();
        if (anterior == StatusVenda.FINALIZADA) {
            for (ItemVendaEntity item : venda.getItens()) {
                if (produtos.reporEstoque(item.getProdutoId(), item.getQuantidade()) != 1) {
                    throw new IllegalStateException("Não foi possível repor o estoque de " + item.getProdutoNome() + ".");
                }
            }
        }
        venda.setStatus(StatusVenda.CANCELADA);
        registrarHistorico(venda, anterior, StatusVenda.CANCELADA);
        return resposta(vendas.saveAndFlush(venda));
    }

    @Transactional
    public VendaResponse adicionarPagamento(Long id, VendaRequest.Pagamento dados) {
        VendaEntity venda = obter(id);
        exigirStatus(venda, StatusVenda.FINALIZADA);
        PagamentoEntity pagamento = pagamento(dados);
        BigDecimal comprometido = venda.getPagamentos().stream()
                .map(PagamentoEntity::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (comprometido.add(pagamento.getValor()).compareTo(venda.getValorTotal()) > 0) {
            throw new IllegalArgumentException("A soma dos pagamentos não pode ultrapassar o total da venda.");
        }
        venda.getPagamentos().add(pagamento);
        return resposta(vendas.saveAndFlush(venda));
    }

    @Transactional
    public VendaResponse confirmarPagamento(Long id, Long pagamentoId) {
        VendaEntity venda = obter(id);
        exigirStatus(venda, StatusVenda.FINALIZADA);
        PagamentoEntity pagamento = venda.getPagamentos().stream()
                .filter(p -> p.getId().equals(pagamentoId)).findFirst()
                .orElseThrow(() -> new NoSuchElementException("Pagamento não encontrado."));
        if (pagamento.getStatus() != StatusPagamento.PENDENTE) {
            throw new IllegalArgumentException("O pagamento já foi confirmado.");
        }
        pagamento.setStatus(StatusPagamento.PAGO);
        pagamento.setDataPagamento(LocalDate.now());
        return resposta(vendas.saveAndFlush(venda));
    }

    private void atualizarDados(VendaEntity venda, VendaRequest request) {
        if (request == null || request.clienteId() == null) {
            throw new IllegalArgumentException("Selecione um cliente.");
        }
        ClienteEntity cliente = clientes.findById(request.clienteId())
                .orElseThrow(() -> new IllegalArgumentException("Cliente não encontrado."));
        if (!cliente.isAtivo()) {
            throw new IllegalArgumentException("Selecione um cliente ativo.");
        }
        if (request.itens() == null || request.itens().isEmpty()) {
            throw new IllegalArgumentException("Adicione pelo menos um produto.");
        }
        Map<Long, ItemVendaEntity> anteriores = new HashMap<>();
        venda.getItens().forEach(item -> anteriores.put(item.getProdutoId(), item));
        Set<Long> usados = new HashSet<>();
        var novosItens = new java.util.ArrayList<ItemVendaEntity>();
        BigDecimal bruto = BigDecimal.ZERO;
        BigDecimal totalItens = BigDecimal.ZERO;
        for (VendaRequest.Item dados : request.itens()) {
            if (dados == null || dados.produtoId() == null || dados.quantidade() == null || dados.quantidade() <= 0
                    || !usados.add(dados.produtoId())) {
                throw new IllegalArgumentException("Produtos e quantidades devem ser válidos e não repetidos.");
            }
            ProdutoEntity produto = produtos.findById(dados.produtoId())
                    .orElseThrow(() -> new IllegalArgumentException("Produto não encontrado."));
            if (!produto.isAtivo()) {
                throw new IllegalArgumentException("O produto " + produto.getNome() + " está inativo.");
            }
            ItemVendaEntity item = new ItemVendaEntity();
            ItemVendaEntity anterior = anteriores.get(produto.getId());
            item.setProdutoId(produto.getId());
            item.setProdutoNome(anterior == null ? produto.getNome() : anterior.getProdutoNome());
            item.setCodigoBarras(anterior == null ? produto.getCodigoBarras() : anterior.getCodigoBarras());
            item.setQuantidade(dados.quantidade());
            item.setValorUnitario(moeda(anterior == null ? produto.getValorVenda() : anterior.getValorUnitario(), "Preço"));
            item.setDesconto(moeda(dados.desconto(), "Desconto do item"));
            BigDecimal subtotal = moeda(item.getValorUnitario().multiply(BigDecimal.valueOf(item.getQuantidade())), "Subtotal");
            if (item.getDesconto().compareTo(subtotal) > 0) {
                throw new IllegalArgumentException("O desconto do item não pode superar seu subtotal.");
            }
            item.setValorTotal(subtotal.subtract(item.getDesconto()));
            bruto = moeda(bruto.add(subtotal), "Subtotal da venda");
            totalItens = totalItens.add(item.getValorTotal());
            novosItens.add(item);
        }
        BigDecimal desconto = moeda(request.desconto(), "Desconto geral");
        if (desconto.compareTo(totalItens) > 0) {
            throw new IllegalArgumentException("O desconto geral não pode superar o total dos itens.");
        }
        BigDecimal total = totalItens.subtract(desconto);
        var novosPagamentos = new java.util.ArrayList<PagamentoEntity>();
        BigDecimal comprometido = BigDecimal.ZERO;
        if (request.pagamentos() != null) {
            for (VendaRequest.Pagamento dados : request.pagamentos()) {
                PagamentoEntity pagamento = pagamento(dados);
                comprometido = comprometido.add(pagamento.getValor());
                novosPagamentos.add(pagamento);
            }
        }
        if (comprometido.compareTo(total) > 0) {
            throw new IllegalArgumentException("A soma dos pagamentos não pode ultrapassar o total da venda.");
        }
        venda.setClienteId(cliente.getId());
        venda.setClienteNome(cliente.getNome());
        venda.setDataVenda(request.dataVenda() == null ? LocalDate.now() : request.dataVenda());
        venda.setValorBruto(bruto);
        venda.setDesconto(desconto);
        venda.setValorTotal(total);
        venda.setObservacao(request.observacao());
        venda.getItens().clear();
        venda.getItens().addAll(novosItens);
        venda.getPagamentos().clear();
        venda.getPagamentos().addAll(novosPagamentos);
    }

    private PagamentoEntity pagamento(VendaRequest.Pagamento dados) {
        if (dados == null || dados.formaPagamento() == null || dados.status() == null) {
            throw new IllegalArgumentException("Informe a forma e o status do pagamento.");
        }
        BigDecimal valor = moeda(dados.valor(), "Valor do pagamento");
        if (valor.signum() <= 0) {
            throw new IllegalArgumentException("O pagamento deve ser maior que zero.");
        }
        PagamentoEntity pagamento = new PagamentoEntity();
        pagamento.setFormaPagamento(dados.formaPagamento());
        pagamento.setValor(valor);
        pagamento.setStatus(dados.status());
        pagamento.setDataPagamento(dados.status() == StatusPagamento.PAGO && dados.dataPagamento() == null
                ? LocalDate.now() : dados.dataPagamento());
        return pagamento;
    }

    private BigDecimal moeda(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() < 0 || valor.compareTo(MAXIMO) > 0) {
            throw new IllegalArgumentException(campo + " inválido.");
        }
        try {
            return valor.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(campo + " deve ter no máximo duas casas decimais.");
        }
    }

    private VendaEntity obter(Long id) {
        return vendas.findById(id).orElseThrow(() -> new NoSuchElementException("Venda não encontrada."));
    }

    private void exigirStatus(VendaEntity venda, StatusVenda status) {
        if (venda.getStatus() != status) {
            throw new IllegalArgumentException("Operação não permitida para o status da venda.");
        }
    }

    private void registrarHistorico(VendaEntity venda, StatusVenda anterior, StatusVenda novo) {
        HistoricoVendaEntity historico = new HistoricoVendaEntity();
        historico.setStatusAnterior(anterior);
        historico.setStatusNovo(novo);
        historico.setDataAlteracao(LocalDateTime.now());
        venda.getHistorico().add(historico);
    }

    private VendaResponse resposta(VendaEntity venda) {
        return new VendaResponse(venda.getId(), String.valueOf(venda.getId()), venda.getClienteId(),
                venda.getClienteNome(), venda.getDataVenda(), venda.getStatus(),
                venda.getItens().stream().map(i -> new VendaResponse.Item(i.getId(), i.getProdutoId(),
                        i.getProdutoNome(), i.getCodigoBarras(), i.getQuantidade(), i.getValorUnitario(),
                        i.getDesconto(), i.getValorTotal())).toList(),
                venda.getPagamentos().stream().map(p -> new VendaResponse.Pagamento(p.getId(),
                        p.getFormaPagamento(), p.getValor(), p.getDataPagamento(), p.getStatus())).toList(),
                venda.getValorBruto(), venda.getDesconto(), venda.getValorTotal(), venda.getObservacao(),
                venda.getHistorico().stream().map(h -> new VendaResponse.Historico(h.getId(),
                        h.getStatusAnterior(), h.getStatusNovo(), h.getDataAlteracao(), h.getObservacao())).toList());
    }
}
