package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.dto.ProdutoRequest;
import br.com.estoke.estoke_api.dto.ProdutoResponse;
import br.com.estoke.estoke_api.entity.FabricanteEntity;
import br.com.estoke.estoke_api.entity.ProdutoEntity;
import br.com.estoke.estoke_api.service.ProdutoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/produtos")
public class ProdutoController {

    private final ProdutoService produtoService;

    public ProdutoController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @PostMapping
    public ResponseEntity<ProdutoResponse> cadastrar(@RequestBody ProdutoRequest request) {
        ProdutoResponse response = toResponse(produtoService.cadastrar(request));
        return ResponseEntity.created(URI.create("/produtos/" + response.id())).body(response);
    }

    @GetMapping
    public List<ProdutoResponse> listar() {
        return produtoService.listar().stream()
                .map(ProdutoController::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public ProdutoResponse buscarPorId(@PathVariable Long id) {
        return toResponse(produtoService.buscarPorId(id));
    }

    @PutMapping("/{id}")
    public ProdutoResponse atualizar(@PathVariable Long id, @RequestBody ProdutoRequest request) {
        return toResponse(produtoService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> inativar(@PathVariable Long id) {
        produtoService.inativar(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> naoEncontrado(NoSuchElementException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("mensagem", exception.getMessage()));
    }

    private static ProdutoResponse toResponse(ProdutoEntity produto) {
        FabricanteEntity fabricante = produto.getFabricante();
        return new ProdutoResponse(
                produto.getId(),
                produto.getNome(),
                produto.getCor(),
                produto.getTamanho(),
                produto.getGenero(),
                produto.getTipoTecido(),
                fabricante == null ? null : fabricante.getId(),
                fabricante == null ? null : fabricante.getNome(),
                produto.getPeso(),
                produto.getGramatura(),
                produto.getCodigoBarras(),
                produto.getQrCode(),
                produto.getDetalhes(),
                produto.getValorCompra(),
                produto.getValorVenda(),
                produto.getValorPromocional(),
                produto.getQuantidadeEstoque(),
                produto.isAtivo());
    }
}
