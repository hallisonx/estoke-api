package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.entity.FabricanteEntity;
import br.com.estoke.estoke_api.service.FabricanteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/fabricantes")
public class FabricanteController {

    private final FabricanteService fabricanteService;

    public FabricanteController(FabricanteService fabricanteService) {
        this.fabricanteService = fabricanteService;
    }

    @GetMapping
    public List<FabricanteEntity> listar() {
        return fabricanteService.listar();
    }

    @PostMapping
    public ResponseEntity<FabricanteEntity> cadastrar(@RequestBody FabricanteEntity fabricante) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fabricanteService.cadastrar(fabricante));
    }

    @PutMapping("/{id}")
    public FabricanteEntity atualizar(
            @PathVariable Long id,
            @RequestBody FabricanteEntity fabricante) {
        return fabricanteService.atualizar(id, fabricante);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> inativar(@PathVariable Long id) {
        fabricanteService.inativar(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(java.util.NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> naoEncontrado(
            java.util.NoSuchElementException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("mensagem", exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> requisicaoInvalida(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("mensagem", exception.getMessage()));
    }
}
