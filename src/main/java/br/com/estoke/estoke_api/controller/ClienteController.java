package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.dto.ClienteRequest;
import br.com.estoke.estoke_api.dto.ClienteResponse;
import br.com.estoke.estoke_api.entity.ClienteEntity;
import br.com.estoke.estoke_api.service.ClienteService;
import br.com.estoke.estoke_api.service.EmailAniversarioService;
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
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    private final EmailAniversarioService emailAniversarioService;

    public ClienteController(ClienteService clienteService, EmailAniversarioService emailAniversarioService) {
        this.clienteService = clienteService;
        this.emailAniversarioService = emailAniversarioService;
    }

    @PostMapping
    public ResponseEntity<ClienteResponse> criar(@RequestBody ClienteRequest request) {
        ClienteResponse response = toResponse(clienteService.criar(request));
        return ResponseEntity.created(URI.create("/clientes/" + response.id())).body(response);
    }

    @GetMapping
    public List<ClienteResponse> listar() {
        return clienteService.listar().stream()
                .map(ClienteController::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public ClienteResponse buscarPorId(@PathVariable Long id) {
        return toResponse(clienteService.buscarPorId(id));
    }

    @PutMapping("/{id}")
    public ClienteResponse atualizar(@PathVariable Long id, @RequestBody ClienteRequest request) {
        return toResponse(clienteService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        clienteService.excluirLogicamente(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/email-aniversario")
    public ResponseEntity<Void> enviarEmailAniversario(@PathVariable Long id) {
        emailAniversarioService.enviar(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(EmailAniversarioService.EmailNaoConfiguradoException.class)
    public ResponseEntity<Map<String, String>> emailNaoConfigurado(
            EmailAniversarioService.EmailNaoConfiguradoException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("mensagem", exception.getMessage()));
    }

    @ExceptionHandler(EmailAniversarioService.FalhaEnvioEmailException.class)
    public ResponseEntity<Map<String, String>> falhaEnvio(EmailAniversarioService.FalhaEnvioEmailException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("mensagem", exception.getMessage()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> naoEncontrado(NoSuchElementException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("mensagem", exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> requisicaoInvalida(IllegalArgumentException exception) {
        return ResponseEntity.badRequest()
                .body(Map.of("mensagem", exception.getMessage()));
    }

    private static ClienteResponse toResponse(ClienteEntity cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getNome(),
                cliente.getCpf(),
                cliente.getDataNascimento(),
                cliente.getEnderecoResidencial(),
                cliente.getEnderecoTrabalho(),
                cliente.getTelefone(),
                cliente.getEmail(),
                cliente.isAtivo(),
                cliente.getDataCadastro());
    }
}
