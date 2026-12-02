package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.dto.ConfiguracaoRequest;
import br.com.estoke.estoke_api.dto.ConfiguracaoResponse;
import br.com.estoke.estoke_api.entity.ConfiguracaoEntity;
import br.com.estoke.estoke_api.service.ConfiguracaoService;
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
@RequestMapping("/configuracoes")
public class ConfiguracaoController {

    private final ConfiguracaoService configuracaoService;

    public ConfiguracaoController(ConfiguracaoService configuracaoService) {
        this.configuracaoService = configuracaoService;
    }

    @PostMapping
    public ResponseEntity<ConfiguracaoResponse> criar(@RequestBody ConfiguracaoRequest request) {
        ConfiguracaoResponse response = toResponse(configuracaoService.criar(request));
        return ResponseEntity.created(URI.create("/configuracoes/" + response.id())).body(response);
    }

    @GetMapping
    public List<ConfiguracaoResponse> listar() {
        return configuracaoService.listar().stream().map(ConfiguracaoController::toResponse).toList();
    }

    @GetMapping("/{id}")
    public ConfiguracaoResponse buscarPorId(@PathVariable Long id) {
        return toResponse(configuracaoService.buscarPorId(id));
    }

    @PutMapping("/{id}")
    public ConfiguracaoResponse atualizar(@PathVariable Long id, @RequestBody ConfiguracaoRequest request) {
        return toResponse(configuracaoService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        configuracaoService.excluirLogicamente(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> naoEncontrado(NoSuchElementException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("mensagem", exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> requisicaoInvalida(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("mensagem", exception.getMessage()));
    }

    private static ConfiguracaoResponse toResponse(ConfiguracaoEntity configuracao) {
        return new ConfiguracaoResponse(
                configuracao.getId(),
                configuracao.getChave(),
                configuracao.getValor(),
                configuracao.getDescricao(),
                configuracao.isAtivo(),
                configuracao.getCriadoEm(),
                configuracao.getAtualizadoEm());
    }
}
