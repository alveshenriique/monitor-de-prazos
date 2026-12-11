package com.monitordeprazos.notificacao.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Evento já processado. Só é gravado pela inserção nativa de {@link EventoProcessadoJpaRepository}.
 */
@Entity
@Table(name = "eventos_processados")
class EventoProcessadoEntity {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "tipo_evento", nullable = false, length = 100)
    private String tipoEvento;

    @Column(name = "ocorrido_em", nullable = false)
    private Instant ocorridoEm;

    @Column(name = "processado_em", nullable = false)
    private Instant processadoEm;

    protected EventoProcessadoEntity() {
    }

    UUID getEventId() {
        return eventId;
    }

    String getTipoEvento() {
        return tipoEvento;
    }

    Instant getOcorridoEm() {
        return ocorridoEm;
    }

    Instant getProcessadoEm() {
        return processadoEm;
    }
}
