package br.com.estoke.estoke_api.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class UsuarioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 150)
    private String nome;

    private String login;

    private String senha;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Papel papel;

    private Boolean ativo;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    // Usuários anteriores ao cadastro de papéis mantêm acesso total e permanecem ativos.
    public Papel getPapel() {
        return papel == null ? Papel.ADMIN : papel;
    }

    public void setPapel(Papel papel) {
        this.papel = papel;
    }

    public boolean isAtivo() {
        return ativo == null || ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}
