package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.entity.UsuarioEntity;
import br.com.estoke.estoke_api.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<UsuarioEntity> autenticar(String login, String senha) {
        if (login == null || senha == null) {
            return Optional.empty();
        }

        Optional<UsuarioEntity> resultado = usuarioRepository.findByLogin(login);
        if (resultado.isEmpty()) {
            return Optional.empty();
        }

        UsuarioEntity usuario = resultado.get();
        String senhaArmazenada = usuario.getSenha();
        boolean senhaValida;
        if (senhaArmazenada != null && isBcryptHash(senhaArmazenada)) {
            senhaValida = passwordEncoder.matches(senha, senhaArmazenada);
        } else {
            senhaValida = senha.equals(senhaArmazenada);
            if (senhaValida) {
                usuario.setSenha(passwordEncoder.encode(senha));
                usuarioRepository.save(usuario);
            }
        }
        return senhaValida ? Optional.of(usuario) : Optional.empty();
    }

    public UsuarioEntity salvar(UsuarioEntity usuario) {
        if (usuario.getLogin() == null || usuario.getLogin().isBlank()
                || usuario.getSenha() == null || usuario.getSenha().isBlank()) {
            throw new IllegalArgumentException("Login e senha são obrigatórios.");
        }

        if (usuarioRepository.findByLogin(usuario.getLogin()).isPresent()) {
            throw new IllegalArgumentException("Login já cadastrado.");
        }

        usuario.setSenha(passwordEncoder.encode(usuario.getSenha()));
        return usuarioRepository.save(usuario);
    }

    public List<UsuarioEntity> listar() {
        return usuarioRepository.findAll();
    }

    private boolean isBcryptHash(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }

}