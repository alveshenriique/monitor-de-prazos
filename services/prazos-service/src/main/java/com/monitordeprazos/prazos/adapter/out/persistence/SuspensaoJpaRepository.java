package com.monitordeprazos.prazos.adapter.out.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SuspensaoJpaRepository extends JpaRepository<SuspensaoEntity, UUID> {

    @Query("""
            select s from SuspensaoEntity s
            where s.inicio <= :fim and s.fim >= :inicio
            order by s.inicio, s.id
            """)
    List<SuspensaoEntity> buscarQueAfetam(@Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);
}
