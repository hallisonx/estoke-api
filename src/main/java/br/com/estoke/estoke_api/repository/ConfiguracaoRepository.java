package br.com.estoke.estoke_api.repository;

import br.com.estoke.estoke_api.entity.ConfiguracaoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConfiguracaoRepository extends JpaRepository<ConfiguracaoEntity, Long> {

    boolean existsByChave(String chave);

    boolean existsByChaveAndIdNot(String chave, Long id);

    Optional<ConfiguracaoEntity> findByChaveAndAtivoTrue(String chave);
}
