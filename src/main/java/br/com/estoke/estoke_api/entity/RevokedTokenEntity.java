package br.com.estoke.estoke_api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "revoked_tokens")
public class RevokedTokenEntity {

    @Id
    private String id;

    @Column(nullable = false)
    private long expiresAtEpochSecond;

    protected RevokedTokenEntity() {
    }

    public RevokedTokenEntity(String id, long expiresAtEpochSecond) {
        this.id = id;
        this.expiresAtEpochSecond = expiresAtEpochSecond;
    }

    public String getId() {
        return id;
    }

    public long getExpiresAtEpochSecond() {
        return expiresAtEpochSecond;
    }
}
