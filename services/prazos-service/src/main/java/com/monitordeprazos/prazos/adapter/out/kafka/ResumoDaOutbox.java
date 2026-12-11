package com.monitordeprazos.prazos.adapter.out.kafka;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Situação da outbox num instante: linhas pendentes, ocorrência da pendente mais antiga e linhas em falha.
 */
record ResumoDaOutbox(long pendentes, Instant maisAntigaPendente, long falhas) {

    Optional<Duration> idadeDaMaisAntiga(Instant agora) {
        return Optional.ofNullable(maisAntigaPendente)
                .map(ocorrida -> Duration.between(ocorrida, agora))
                .map(idade -> idade.isNegative() ? Duration.ZERO : idade);
    }
}
