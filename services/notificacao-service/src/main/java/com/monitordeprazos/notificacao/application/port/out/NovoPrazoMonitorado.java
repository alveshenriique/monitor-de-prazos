package com.monitordeprazos.notificacao.application.port.out;

import com.monitordeprazos.notificacao.application.port.PrazoComUrgencia;
import java.util.Objects;
import java.util.UUID;

/**
 * Notificação de que um prazo passou a ser monitorado.
 *
 * @param eventId evento que originou o prazo, usado como identificador da notificação
 */
public record NovoPrazoMonitorado(UUID eventId, PrazoComUrgencia prazo) {

    public NovoPrazoMonitorado {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(prazo, "prazo");
    }
}
