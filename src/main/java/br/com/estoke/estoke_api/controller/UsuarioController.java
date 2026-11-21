package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.dto.CriarUsuarioRequest;
import br.com.estoke.estoke_api.dto.UsuarioResponse;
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

    @GetMapping("/usuarios")
    public List<UsuarioResponse> listar() {
        return usuarioService.listar().stream()
                .map(usuario -> new UsuarioResponse(usuario.getId(), usuario.getLogin()))
                .toList();
    }

    @PostMapping("/usuarios")
    public ResponseEntity<?> criarUsuario(@RequestBody CriarUsuarioRequest request) {
        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setLogin(request.login());
        usuario.setSenha(request.senha());
        try {
            UsuarioEntity novoUsuario = usuarioService.salvar(usuario);
            return ResponseEntity.ok(new UsuarioResponse(novoUsuario.getId(), novoUsuario.getLogin()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "sucesso", false,
                            "mensagem", e.getMessage()
                    )
            );
        }
    }


}
