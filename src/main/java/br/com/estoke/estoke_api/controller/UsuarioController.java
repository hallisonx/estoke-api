package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.dto.UsuarioRequest;
import br.com.estoke.estoke_api.dto.UsuarioResponse;
import br.com.estoke.estoke_api.entity.UsuarioEntity;
import br.com.estoke.estoke_api.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        exigirAdministrador(jwt);
        return usuarioService.listar().stream()
                .map(UsuarioController::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public UsuarioResponse buscarPorId(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        exigirAdministrador(jwt);
        return toResponse(usuarioService.buscarPorId(id));
    }

    // O cadastro é público somente para criar o primeiro usuário do sistema.
    @PostMapping
    public ResponseEntity<UsuarioResponse> criar(
            @RequestBody UsuarioRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        UsuarioResponse response = toResponse(usuarioService.criar(request, jwt == null ? null : jwt.getSubject()));
        return ResponseEntity.created(URI.create("/usuarios/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    public UsuarioResponse atualizar(
            @PathVariable Long id,
            @RequestBody UsuarioRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        exigirAdministrador(jwt);
        return toResponse(usuarioService.atualizar(id, request, jwt.getSubject()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        exigirAdministrador(jwt);
        usuarioService.excluirLogicamente(id, jwt.getSubject());
        return ResponseEntity.noContent().build();
    }

    private void exigirAdministrador(Jwt jwt) {
        if (jwt == null || !usuarioService.isAdministradorAtivo(jwt.getSubject())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso restrito a administradores.");
        }
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(NoSuchElementException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("sucesso", false, "mensagem", exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> requisicaoInvalida(IllegalArgumentException exception) {
        return ResponseEntity.badRequest()
                .body(Map.of("sucesso", false, "mensagem", exception.getMessage()));
    }

    private static UsuarioResponse toResponse(UsuarioEntity usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getLogin(),
                usuario.getPapel(),
                usuario.isAtivo());
    }
}
