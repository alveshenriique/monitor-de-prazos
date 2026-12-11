package com.monitordeprazos.prazos.adapter.out.kafka;

import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Apaga as linhas publicadas há mais tempo que o período de retenção. Linhas pendentes e em falha ficam.
 */
@Component
class OutboxLimpeza {

    private static final Logger log = LoggerFactory.getLogger(OutboxLimpeza.class);

    private final OutboxJpaRepository repository;
    private final TransactionTemplate transacao;
    private final Clock clock;
    private final OutboxProperties properties;

    OutboxLimpeza(OutboxJpaRepository repository, TransactionTemplate transacao, Clock clock,
            OutboxProperties properties) {
        this.repository = repository;
        this.transacao = transacao;
        this.clock = clock;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${prazos.outbox.limpeza.intervalo}")
    void limpar() {
        try {
            int apagadas = apagarPublicadasAntigas();
            if (apagadas > 0) {
                log.info("{} linha(s) publicada(s) apagada(s) da outbox", apagadas);
            }
        } catch (RuntimeException e) {
            log.error("Limpeza da outbox falhou; será tentada de novo no próximo ciclo", e);
        }
    }

    int apagarPublicadasAntigas() {
        Instant limite = clock.instant().minus(properties.limpeza().reterPor());
        Integer apagadas = transacao.execute(status ->
                repository.apagarPublicadasAntesDe(StatusOutbox.PUBLICADO, limite));
        return apagadas == null ? 0 : apagadas;
    }
}
