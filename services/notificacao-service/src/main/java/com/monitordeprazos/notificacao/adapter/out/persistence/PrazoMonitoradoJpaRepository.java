package com.monitordeprazos.notificacao.adapter.out.persistence;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface PrazoMonitoradoJpaRepository extends JpaRepository<PrazoMonitoradoEntity, UUID> {

    Page<PrazoMonitoradoEntity> findByVencimentoBetween(LocalDate desde, LocalDate ate, Pageable pagina);
}
