package br.com.estoke.estoke_api.repository;

import br.com.estoke.estoke_api.entity.ProdutoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProdutoRepository extends JpaRepository<ProdutoEntity, Long> {
    @Modifying
    @Query("update ProdutoEntity p set p.quantidadeEstoque = p.quantidadeEstoque - :quantidade "
            + "where p.id = :id and p.ativo = true and p.quantidadeEstoque >= :quantidade")
    int baixarEstoque(@Param("id") Long id, @Param("quantidade") int quantidade);

    @Modifying
    @Query("update ProdutoEntity p set p.quantidadeEstoque = p.quantidadeEstoque + :quantidade "
            + "where p.id = :id and p.quantidadeEstoque <= 2147483647 - :quantidade")
    int reporEstoque(@Param("id") Long id, @Param("quantidade") int quantidade);
}
