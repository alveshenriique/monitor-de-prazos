package com.monitordeprazos.prazos.adapter.out.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BackoffTest {

    private final OutboxProperties.Backoff backoff =
            new OutboxProperties.Backoff(Duration.ofSeconds(1), 2.0, Duration.ofMinutes(10));

    @ParameterizedTest(name = "após {0} falha(s), espera {1}")
    @CsvSource({
            "1, PT1S",
            "2, PT2S",
            "3, PT4S",
            "10, PT8M32S",
            "11, PT10M",
            "60, PT10M"
    })
    void dobraAEsperaACadaFalhaAteOMaximo(int falhas, Duration esperada) {
        assertThat(backoff.aposFalhas(falhas)).isEqualTo(esperada);
    }
}
