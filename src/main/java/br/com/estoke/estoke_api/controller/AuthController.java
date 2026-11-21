package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.dto.LoginRequest;
import br.com.estoke.estoke_api.dto.SessionResponse;
import br.com.estoke.estoke_api.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        return authService.login(request.login(), request.senha())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(401).body(
                        Map.of("sucesso", false, "mensagem", "Usuário ou senha inválidos")));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Map<String, Object>> logout(@AuthenticationPrincipal Jwt jwt) {
        authService.logout(jwt);
        return ResponseEntity.ok(Map.of("sucesso", true, "mensagem", "Logout realizado com sucesso"));
    }

    @GetMapping("/auth/session")
    public SessionResponse session(@AuthenticationPrincipal Jwt jwt) {
        return authService.session(jwt);
    }
}
