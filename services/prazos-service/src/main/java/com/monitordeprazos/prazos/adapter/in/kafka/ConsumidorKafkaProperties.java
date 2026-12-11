package com.monitordeprazos.prazos.adapter.in.kafka;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Retry das falhas transitórias do consumidor, em {@code prazos.kafka.consumidor.retry}.
 */
@ConfigurationProperties("prazos.kafka.consumidor")
record ConsumidorKafkaProperties(Retry retry) {

    record Retry(int tentativas, Duration intervaloInicial, double multiplicador, Duration intervaloMaximo) {
    }
}
