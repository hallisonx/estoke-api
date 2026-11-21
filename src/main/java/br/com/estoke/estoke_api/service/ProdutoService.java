package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.dto.ProdutoRequest;
import br.com.estoke.estoke_api.entity.FabricanteEntity;
import br.com.estoke.estoke_api.entity.ProdutoEntity;
import br.com.estoke.estoke_api.repository.FabricanteRepository;
import br.com.estoke.estoke_api.repository.ProdutoRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final FabricanteRepository fabricanteRepository;

    public ProdutoService(ProdutoRepository produtoRepository, FabricanteRepository fabricanteRepository) {
        this.produtoRepository = produtoRepository;
        this.fabricanteRepository = fabricanteRepository;
    }

    public ProdutoEntity cadastrar(ProdutoRequest request) {
        ProdutoEntity produto = new ProdutoEntity();
        atualizarDados(produto, request);
        produto.setAtivo(true);
        return produtoRepository.save(produto);
    }

    public List<ProdutoEntity> listar() {
        return produtoRepository.findAll();
    }

    public ProdutoEntity buscarPorId(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Produto não encontrado."));
    }

    public ProdutoEntity atualizar(Long id, ProdutoRequest request) {
        ProdutoEntity produto = buscarPorId(id);
        atualizarDados(produto, request);
        return produtoRepository.save(produto);
    }

    public void inativar(Long id) {
        ProdutoEntity produto = buscarPorId(id);
        produto.setAtivo(false);
        produtoRepository.save(produto);
    }

    private void atualizarDados(ProdutoEntity produto, ProdutoRequest request) {
        produto.setNome(request.nome());
        produto.setCor(request.cor());
        produto.setTamanho(request.tamanho());
        produto.setGenero(request.genero());
        produto.setTipoTecido(request.tipoTecido());
        produto.setFabricante(buscarFabricante(request.fabricanteId()));
        produto.setPeso(request.peso());
        produto.setGramatura(request.gramatura());
        produto.setCodigoBarras(request.codigoBarras());
        produto.setQrCode(request.qrCode());
        produto.setDetalhes(request.detalhes());
        produto.setValorCompra(request.valorCompra());
        produto.setValorVenda(request.valorVenda());
        produto.setValorPromocional(request.valorPromocional());
        produto.setQuantidadeEstoque(request.quantidadeEstoque());
    }

    private FabricanteEntity buscarFabricante(Long fabricanteId) {
        if (fabricanteId == null) {
            return null;
        }
        return fabricanteRepository.findById(fabricanteId)
                .orElseThrow(() -> new NoSuchElementException("Fabricante não encontrado."));
    }
}
