package com.monitordeprazos.prazos.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PrazoJpaRepository extends JpaRepository<PrazoEntity, UUID> {
}
