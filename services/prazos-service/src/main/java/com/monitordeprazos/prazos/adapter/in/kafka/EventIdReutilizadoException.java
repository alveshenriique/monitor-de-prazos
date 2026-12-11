package com.monitordeprazos.prazos.adapter.in.kafka;

import java.util.UUID;

/**
 * Evento com eventId já processado e conteúdo diferente do original. Reprocessar não adianta:
 * a mensagem vai direto para a DLT.
 */
class EventIdReutilizadoException extends RuntimeException {

    EventIdReutilizadoException(String eventId, UUID prazoOriginal) {
        super(("O eventId %s já gerou o prazo %s com outro número de processo, data de disponibilização "
                + "ou prazo.").formatted(eventId, prazoOriginal));
    }
}
