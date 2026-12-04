package br.com.estoke.estoke_api.repository;

import br.com.estoke.estoke_api.entity.StatusVenda;
import br.com.estoke.estoke_api.entity.VendaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface VendaRepository extends JpaRepository<VendaEntity, Long> {
    List<VendaEntity> findByStatusOrderByDataVendaAscIdAsc(StatusVenda status);

    @Query("""
            select v from VendaEntity v
            where (:numero is null or v.id = :numero)
              and (:cliente is null or lower(v.clienteNome) like lower(concat('%', :cliente, '%')))
              and (:inicio is null or v.dataVenda >= :inicio)
              and (:fim is null or v.dataVenda <= :fim)
              and (:status is null or v.status = :status)
            """)
    Page<VendaEntity> consultar(@Param("numero") Long numero, @Param("cliente") String cliente,
                                @Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim,
                                @Param("status") StatusVenda status, Pageable pageable);
}
