package com.monitordeprazos.notificacao;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.web.client.RestClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class NotificacaoServiceApplicationTests {

    private final RestClient restClient;
    private final Flyway flyway;
    private final KafkaAdmin kafkaAdmin;

    NotificacaoServiceApplicationTests(@LocalServerPort int porta, Flyway flyway, KafkaAdmin kafkaAdmin) {
        this.restClient = RestClient.create("http://localhost:" + porta);
        this.flyway = flyway;
        this.kafkaAdmin = kafkaAdmin;
    }

    @Test
    void healthCheckRespondeUp() {
        String corpo = restClient.get().uri("/actuator/health").retrieve().body(String.class);

        assertThat(corpo).contains("\"status\":\"UP\"");
    }

    @Test
    void migracaoInicialAplicadaNoPostgres() {
        var info = flyway.info();

        assertThat(info.current()).isNotNull();
        assertThat(info.current().getVersion().getVersion()).isEqualTo("1");
        assertThat(info.pending()).isEmpty();
    }

    @Test
    void conectaAoKafkaReal() {
        assertThat(kafkaAdmin.clusterId()).isNotBlank();
    }
}
