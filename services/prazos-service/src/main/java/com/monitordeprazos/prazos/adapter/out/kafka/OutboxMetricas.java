package com.monitordeprazos.prazos.adapter.out.kafka;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.TimeGauge;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/**
 * Métricas da outbox expostas pelo Actuator em /actuator/metrics. Cada leitura consulta o banco.
 */
@Component
class OutboxMetricas implements MeterBinder {

    static final String PENDENTES = "prazos.outbox.pendentes";
    static final String IDADE_DA_MAIS_ANTIGA = "prazos.outbox.pendente.mais.antiga.idade";
    static final String FALHAS = "prazos.outbox.falhas";

    private final OutboxJpaRepository repository;
    private final Clock clock;

    OutboxMetricas(OutboxJpaRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder(PENDENTES, () -> repository.resumir().pendentes())
                .description("Linhas da outbox aguardando publicação")
                .register(registry);
        TimeGauge.builder(IDADE_DA_MAIS_ANTIGA, () -> repository.resumir().idadeDaMaisAntiga(clock.instant())
                        .orElse(Duration.ZERO).toMillis(), TimeUnit.MILLISECONDS)
                .description("Tempo desde a ocorrência da linha pendente mais antiga, zero sem pendentes")
                .register(registry);
        Gauge.builder(FALHAS, () -> repository.resumir().falhas())
                .description("Linhas da outbox marcadas como falha definitiva")
                .register(registry);
    }
}
