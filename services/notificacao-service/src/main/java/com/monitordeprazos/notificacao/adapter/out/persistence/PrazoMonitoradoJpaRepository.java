package com.monitordeprazos.notificacao.adapter.out.persistence;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface PrazoMonitoradoJpaRepository extends JpaRepository<PrazoMonitoradoEntity, UUID> {

    /**
     * O padrão é aplicado ao número sem pontos e traços, para a busca aceitar o número com ou sem máscara.
     */
    @Query("""
            select p from PrazoMonitoradoEntity p
            where p.vencimento between :desde and :ate
              and replace(replace(p.numeroProcesso, '.', ''), '-', '') like :padrao
            """)
    Page<PrazoMonitoradoEntity> listar(@Param("desde") LocalDate desde, @Param("ate") LocalDate ate,
            @Param("padrao") String padraoDosDigitos, Pageable pagina);
}
