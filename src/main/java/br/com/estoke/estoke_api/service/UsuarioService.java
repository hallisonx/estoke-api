package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.entity.UsuarioEntity;
import br.com.estoke.estoke_api.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(
            UsuarioRepository usuarioRepository) {

        this.usuarioRepository = usuarioRepository;
    }

    public boolean login(
            String login,
            String senha) {

        Optional<UsuarioEntity> usuario =
                usuarioRepository.findByLogin(login);

        return usuario.isPresent()
                && usuario.get()
                .getSenha()
                .equals(senha);
    }

    public UsuarioEntity salvar(UsuarioEntity usuario) {

        if (usuarioRepository.findByLogin(usuario.getLogin()).isPresent()) {
            throw new RuntimeException("Login já cadastrado.");
        }

        return usuarioRepository.save(usuario);
    }

    public List<UsuarioEntity> listar() {
        return usuarioRepository.findAll();
    }

}