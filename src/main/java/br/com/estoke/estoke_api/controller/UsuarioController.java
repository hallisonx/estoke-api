package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.dto.LoginRequest;
import br.com.estoke.estoke_api.entity.UsuarioEntity;
import br.com.estoke.estoke_api.service.UsuarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody LoginRequest request) {

        boolean autenticado =
                usuarioService.login(
                        request.login(),
                        request.senha());

        if (autenticado) {
            return ResponseEntity.ok(
                    Map.of(
                            "sucesso", true,
                            "mensagem", "Login realizado com sucesso"
                    )
            );
        }

        return ResponseEntity.status(401).body(
                Map.of(
                        "sucesso", false,
                        "mensagem", "Usuário ou senha inválidos"
                )
        );
    }

    @GetMapping("/usuarios")
    public List<UsuarioEntity> listar() {
        return usuarioService.listar();
    }

    @PostMapping("/usuarios")
    public ResponseEntity<?> criarUsuario(@RequestBody UsuarioEntity usuario) {

        try {
            UsuarioEntity novoUsuario = usuarioService.salvar(usuario);
            return ResponseEntity.ok(novoUsuario);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "sucesso", false,
                            "mensagem", e.getMessage()
                    )
            );
        }
    }


}
