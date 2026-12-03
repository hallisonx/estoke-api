package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.dto.UsuarioRequest;
import br.com.estoke.estoke_api.entity.Papel;
import br.com.estoke.estoke_api.entity.UsuarioEntity;
import br.com.estoke.estoke_api.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.NoSuchElementException;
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

        Optional<UsuarioEntity> resultado = usuarioRepository.findByLogin(login)
                .filter(UsuarioEntity::isAtivo);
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

    public synchronized UsuarioEntity criar(UsuarioRequest request, String loginAutenticado) {
        if (loginAutenticado == null) {
            if (existemUsuarios()) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticação necessária.");
            }
        } else if (!isAdministradorAtivo(loginAutenticado)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso restrito a administradores.");
        }
        validar(request);
        if (request.senha() == null || request.senha().isBlank()) {
            throw new IllegalArgumentException("Senha é obrigatória.");
        }
        String login = request.login().trim();
        if (usuarioRepository.findByLogin(login).isPresent()) {
            throw new IllegalArgumentException("Login já cadastrado.");
        }

        UsuarioEntity usuario = new UsuarioEntity();
        usuario.setNome(request.nome().trim());
        usuario.setLogin(login);
        usuario.setSenha(passwordEncoder.encode(request.senha()));
        // O primeiro usuário precisa ser administrador para gerenciar os demais.
        usuario.setPapel(usuarioRepository.count() == 0 ? Papel.ADMIN : papelOuPadrao(request));
        usuario.setAtivo(request.ativo() == null || request.ativo());
        return usuarioRepository.save(usuario);
    }

    public UsuarioEntity atualizar(Long id, UsuarioRequest request, String loginAutenticado) {
        validar(request);
        UsuarioEntity usuario = buscarPorId(id);
        String login = request.login().trim();
        Optional<UsuarioEntity> existente = usuarioRepository.findByLogin(login);
        if (existente.isPresent() && !existente.get().getId().equals(id)) {
            throw new IllegalArgumentException("Login já cadastrado.");
        }

        Papel papel = papelOuPadrao(request);
        boolean ativo = request.ativo() == null || request.ativo();
        boolean usuarioAutenticado = usuario.getLogin().equals(loginAutenticado);
        if (usuarioAutenticado && (!ativo || papel != usuario.getPapel())) {
            throw new IllegalArgumentException(
                    "Você não pode inativar nem alterar o papel do seu próprio usuário.");
        }
        if (usuario.isAtivo() && usuario.getPapel() == Papel.ADMIN && (!ativo || papel != Papel.ADMIN)) {
            garantirOutroAdministradorAtivo(usuario);
        }

        usuario.setNome(request.nome().trim());
        usuario.setLogin(login);
        usuario.setPapel(papel);
        usuario.setAtivo(ativo);
        if (request.senha() != null && !request.senha().isBlank()) {
            usuario.setSenha(passwordEncoder.encode(request.senha()));
        }
        return usuarioRepository.save(usuario);
    }

    public void excluirLogicamente(Long id, String loginAutenticado) {
        UsuarioEntity usuario = buscarPorId(id);
        if (usuario.getLogin().equals(loginAutenticado)) {
            throw new IllegalArgumentException("Você não pode excluir o seu próprio usuário.");
        }
        if (usuario.isAtivo() && usuario.getPapel() == Papel.ADMIN) {
            garantirOutroAdministradorAtivo(usuario);
        }
        usuario.setAtivo(false);
        usuarioRepository.save(usuario);
    }

    public UsuarioEntity buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Usuário não encontrado."));
    }

    public Optional<UsuarioEntity> buscarPorLogin(String login) {
        return usuarioRepository.findByLogin(login);
    }

    public boolean isAdministradorAtivo(String login) {
        return buscarPorLogin(login)
                .filter(UsuarioEntity::isAtivo)
                .filter(usuario -> usuario.getPapel() == Papel.ADMIN)
                .isPresent();
    }

    public List<UsuarioEntity> listar() {
        return usuarioRepository.findAll();
    }

    public boolean existemUsuarios() {
        return usuarioRepository.count() > 0;
    }

    private void garantirOutroAdministradorAtivo(UsuarioEntity usuario) {
        boolean existeOutro = usuarioRepository.findAll().stream()
                .anyMatch(item -> !item.getId().equals(usuario.getId())
                        && item.isAtivo() && item.getPapel() == Papel.ADMIN);
        if (!existeOutro) {
            throw new IllegalArgumentException("É necessário manter ao menos um administrador ativo.");
        }
    }

    private Papel papelOuPadrao(UsuarioRequest request) {
        return request.papel() == null ? Papel.VENDEDOR : request.papel();
    }

    private void validar(UsuarioRequest request) {
        if (request.nome() == null || request.nome().isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório.");
        }
        if (request.login() == null || request.login().isBlank()) {
            throw new IllegalArgumentException("Login é obrigatório.");
        }
    }

    private boolean isBcryptHash(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }

}
