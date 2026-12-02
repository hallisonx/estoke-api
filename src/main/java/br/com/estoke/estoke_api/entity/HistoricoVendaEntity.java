package br.com.estoke.estoke_api.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "historico_vendas")
@Getter
@Setter
public class HistoricoVendaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private StatusVenda statusAnterior;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusVenda statusNovo;

    @Column(nullable = false)
    private LocalDateTime dataAlteracao;

    private String observacao;
}
