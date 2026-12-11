package com.monitordeprazos.notificacao.application.port.in;

import com.monitordeprazos.notificacao.application.port.PrazoComUrgencia;
import java.util.UUID;

/**
 * Resultado do recebimento de um PrazoCalculado.
 */
public sealed interface ResultadoDoRecebimento {

    /** O prazo passou a ser monitorado e a notificação foi agendada para depois do commit. */
    record Registrado(PrazoComUrgencia prazo) implements ResultadoDoRecebimento {
    }

    /** O evento já tinha sido processado e foi descartado sem efeito. */
    record EventoRepetido(UUID eventId) implements ResultadoDoRecebimento {
    }

    /**
     * O prazo já era monitorado por causa de outro evento. O evento novo fica registrado como processado,
     * mas o prazo gravado não muda.
     */
    record PrazoJaMonitorado(UUID eventId, UUID prazoId) implements ResultadoDoRecebimento {
    }
}
