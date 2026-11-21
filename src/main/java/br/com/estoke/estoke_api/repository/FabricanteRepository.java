package br.com.estoke.estoke_api.repository;

import br.com.estoke.estoke_api.entity.FabricanteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FabricanteRepository extends JpaRepository<FabricanteEntity, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
