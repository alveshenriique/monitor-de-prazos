package com.monitordeprazos.prazos.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Chave de idempotência processada. A gravação é feita só pelo INSERT nativo de
 * {@link ChaveIdempotenciaJpaRepository#reservar}; a entidade existe para consulta e validação do esquema.
 */
@Entity
@Table(name = "chaves_idempotencia")
class ChaveIdempotenciaEntity {

    @Id
    @Column(name = "chave", length = 255)
    private String chave;

    @Column(name = "prazo_id", nullable = false)
    private UUID prazoId;

    @Column(name = "registrada_em", nullable = false)
    private Instant registradaEm;

    protected ChaveIdempotenciaEntity() {
    }

    String getChave() {
        return chave;
    }

    UUID getPrazoId() {
        return prazoId;
    }

    Instant getRegistradaEm() {
        return registradaEm;
    }
}
