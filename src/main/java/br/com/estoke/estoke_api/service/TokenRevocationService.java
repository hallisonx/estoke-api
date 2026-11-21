package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.entity.RevokedTokenEntity;
import br.com.estoke.estoke_api.repository.RevokedTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class TokenRevocationService {

    private final RevokedTokenRepository revokedTokenRepository;

    public TokenRevocationService(RevokedTokenRepository revokedTokenRepository) {
        this.revokedTokenRepository = revokedTokenRepository;
    }

    public boolean isRevoked(String tokenId) {
        return revokedTokenRepository.existsById(tokenId);
    }

    @Transactional
    public void revoke(String tokenId, Instant expiresAt) {
        revokedTokenRepository.deleteByExpiresAtEpochSecondLessThan(Instant.now().getEpochSecond());
        revokedTokenRepository.save(new RevokedTokenEntity(tokenId, expiresAt.getEpochSecond()));
    }
}
