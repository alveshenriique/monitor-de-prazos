package com.monitordeprazos.prazos.adapter.out.kafka;

import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Liga o agendamento do relay e da limpeza da outbox e registra o health indicator {@code outbox}.
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(OutboxProperties.class)
class OutboxConfig {

    @Bean
    OutboxHealthIndicator outboxHealthIndicator(OutboxJpaRepository repository, Clock clock,
            OutboxProperties properties) {
        return new OutboxHealthIndicator(repository, clock, properties.saude().idadeMaxima());
    }
}
