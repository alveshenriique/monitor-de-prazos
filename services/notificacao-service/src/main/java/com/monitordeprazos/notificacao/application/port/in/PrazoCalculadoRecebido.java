package com.monitordeprazos.notificacao.application.port.in;

import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento PrazoCalculado recebido do prazos-service, já convertido para o modelo deste serviço.
 *
 * @param eventId identificador do envelope, igual em todas as entregas do mesmo evento
 * @param ocorridoEm momento em que o prazos-service calculou o prazo
 * @param prazo prazo a monitorar
 */
public record PrazoCalculadoRecebido(UUID eventId, Instant ocorridoEm, PrazoMonitorado prazo) {

    public PrazoCalculadoRecebido {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(ocorridoEm, "ocorridoEm");
        Objects.requireNonNull(prazo, "prazo");
    }
}
