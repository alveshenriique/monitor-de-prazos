package com.monitordeprazos.notificacao.adapter.in.kafka;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Retry das falhas transitórias do consumidor, em {@code notificacao.kafka.consumidor.retry}.
 */
@ConfigurationProperties("notificacao.kafka.consumidor")
record ConsumidorKafkaProperties(Retry retry) {

    record Retry(int tentativas, Duration intervaloInicial, double multiplicador, Duration intervaloMaximo) {
    }
}
