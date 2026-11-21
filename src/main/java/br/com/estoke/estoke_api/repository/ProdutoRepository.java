package br.com.estoke.estoke_api.repository;

import br.com.estoke.estoke_api.entity.ProdutoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProdutoRepository extends JpaRepository<ProdutoEntity, Long> {
}
