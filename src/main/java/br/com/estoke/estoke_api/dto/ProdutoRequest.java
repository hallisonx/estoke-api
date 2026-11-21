package br.com.estoke.estoke_api.dto;

import br.com.estoke.estoke_api.entity.Genero;
import br.com.estoke.estoke_api.entity.TipoTecido;

import java.math.BigDecimal;

public record ProdutoRequest(
        String nome,
        String cor,
        String tamanho,
        Genero genero,
        TipoTecido tipoTecido,
        Long fabricanteId,
        BigDecimal peso,
        BigDecimal gramatura,
        String codigoBarras,
        String qrCode,
        String detalhes,
        BigDecimal valorCompra,
        BigDecimal valorVenda,
        BigDecimal valorPromocional,
        Integer quantidadeEstoque) {
}
