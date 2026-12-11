package com.monitordeprazos.prazos.adapter.out.kafka;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

/**
 * Fica DOWN quando a linha pendente mais antiga da outbox passa da idade máxima configurada,
 * sinal de que o relay não consegue publicar. Linhas em falha definitiva aparecem nos detalhes,
 * mas não derrubam o indicador.
 */
class OutboxHealthIndicator implements HealthIndicator {

    private final OutboxJpaRepository repository;
    private final Clock clock;
    private final Duration idadeMaxima;

    OutboxHealthIndicator(OutboxJpaRepository repository, Clock clock, Duration idadeMaxima) {
        this.repository = repository;
        this.clock = clock;
        this.idadeMaxima = idadeMaxima;
    }

    @Override
    public Health health() {
        ResumoDaOutbox resumo = repository.resumir();
        Optional<Duration> idade = resumo.idadeDaMaisAntiga(clock.instant());
        boolean atrasada = idade.filter(valor -> valor.compareTo(idadeMaxima) > 0).isPresent();
        Health.Builder saude = atrasada ? Health.down() : Health.up();
        return saude
                .withDetail("pendentes", resumo.pendentes())
                .withDetail("idadeDaPendenteMaisAntiga", idade.orElse(Duration.ZERO).toString())
                .withDetail("idadeMaxima", idadeMaxima.toString())
                .withDetail("falhas", resumo.falhas())
                .build();
    }
}
