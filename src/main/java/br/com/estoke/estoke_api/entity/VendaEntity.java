package br.com.estoke.estoke_api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "vendas")
@Getter
@Setter
public class VendaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long versao;

    @Column(nullable = false)
    private Long clienteId;

    @Column(nullable = false)
    private String clienteNome;

    @Column(nullable = false)
    private LocalDate dataVenda;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusVenda status;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal desconto;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valorBruto;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal;

    private String observacao;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "venda_id", nullable = false)
    private List<ItemVendaEntity> itens = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "venda_id", nullable = false)
    private List<PagamentoEntity> pagamentos = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "venda_id", nullable = false)
    @OrderBy("id ASC")
    private List<HistoricoVendaEntity> historico = new ArrayList<>();
}
