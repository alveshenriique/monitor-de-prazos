package com.monitordeprazos.prazos.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Chave de idempotência processada, única por canal. A gravação é feita só pelo INSERT nativo de
 * {@link ChaveIdempotenciaJpaRepository#reservar}; a entidade existe para consulta e validação do esquema.
 */
@Entity
@Table(name = "chaves_idempotencia")
class ChaveIdempotenciaEntity {

    @EmbeddedId
    private ChaveIdempotenciaId id;

    @Column(name = "hash_conteudo", nullable = false, length = 64)
    private String hashConteudo;

    @Column(name = "prazo_id", nullable = false)
    private UUID prazoId;

    @Column(name = "registrada_em", nullable = false)
    private Instant registradaEm;

    protected ChaveIdempotenciaEntity() {
    }

    ChaveIdempotenciaId getId() {
        return id;
    }

    String getHashConteudo() {
        return hashConteudo;
    }

    UUID getPrazoId() {
        return prazoId;
    }

    Instant getRegistradaEm() {
        return registradaEm;
    }
}
