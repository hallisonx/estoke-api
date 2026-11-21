package br.com.estoke.estoke_api.repository;

import br.com.estoke.estoke_api.entity.RevokedTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RevokedTokenRepository extends JpaRepository<RevokedTokenEntity, String> {

    void deleteByExpiresAtEpochSecondLessThan(long epochSecond);
}
