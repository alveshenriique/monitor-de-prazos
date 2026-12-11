package com.monitordeprazos.notificacao.application.port;

import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import com.monitordeprazos.notificacao.domain.model.Urgencia;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Prazo monitorado com a urgência calculada para um dia. A urgência muda com o passar dos dias e por isso
 * não é gravada: é calculada a cada leitura.
 */
public record PrazoComUrgencia(PrazoMonitorado prazo, Urgencia urgencia, long diasCorridosAteVencimento) {

    public PrazoComUrgencia {
        Objects.requireNonNull(prazo, "prazo");
        Objects.requireNonNull(urgencia, "urgencia");
    }

    public static PrazoComUrgencia em(LocalDate hoje, PrazoMonitorado prazo) {
        return new PrazoComUrgencia(prazo, Urgencia.de(prazo.vencimento(), hoje),
                ChronoUnit.DAYS.between(hoje, prazo.vencimento()));
    }
}
