package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.dto.LoginResponse;
import br.com.estoke.estoke_api.dto.SessionResponse;
import br.com.estoke.estoke_api.entity.UsuarioEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UsuarioService usuarioService;
    private final JwtEncoder jwtEncoder;
    private final TokenRevocationService tokenRevocationService;
    private final Duration tokenLifetime;

    public AuthService(
            UsuarioService usuarioService,
            JwtEncoder jwtEncoder,
            TokenRevocationService tokenRevocationService,
            @Value("${app.jwt.expiration-seconds}") long expirationSeconds) {
        if (expirationSeconds <= 0) {
            throw new IllegalArgumentException("A expiração do JWT deve ser maior que zero.");
        }
        this.usuarioService = usuarioService;
        this.jwtEncoder = jwtEncoder;
        this.tokenRevocationService = tokenRevocationService;
        this.tokenLifetime = Duration.ofSeconds(expirationSeconds);
    }

    public Optional<LoginResponse> login(String login, String senha) {
        return usuarioService.autenticar(login, senha)
                .map(usuario -> criarToken(usuario, Instant.now()));
    }

    public void logout(Jwt jwt) {
        tokenRevocationService.revoke(jwt.getId(), jwt.getExpiresAt());
    }

    public SessionResponse session(Jwt jwt) {
        UsuarioEntity usuario = usuarioService.buscarPorLogin(jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário não encontrado."));
        if (!usuario.isAtivo()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuário inativo.");
        }
        String nome = usuario.getNome();
        return new SessionResponse(true, jwt.getSubject(),
                nome == null || nome.isBlank() ? usuario.getLogin() : nome, usuario.getPapel(), jwt.getExpiresAt());
    }

    private LoginResponse criarToken(UsuarioEntity usuario, Instant issuedAt) {
        Instant expiresAt = issuedAt.plus(tokenLifetime);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .subject(usuario.getLogin())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new LoginResponse(token, "Bearer", tokenLifetime.toSeconds());
    }
}
