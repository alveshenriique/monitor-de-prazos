package com.monitordeprazos.prazos;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Sobe Kafka e Postgres reais para os testes de integração.
 * As imagens, os tópicos e o número de partições são os mesmos do infra/docker-compose.yml.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    static final String IMAGEM_KAFKA = "apache/kafka:4.4.0";
    static final String IMAGEM_POSTGRES = "postgres:18-alpine";
    static final int PARTICOES = 3;
    public static final String TOPICO_PUBLICACOES = "publicacoes.recebidas";
    public static final String TOPICO_PUBLICACOES_DLT = "publicacoes.recebidas.dlt";
    public static final String TOPICO_PRAZOS_CALCULADOS = "prazos.calculados";
    public static final String TOPICO_PRAZOS_CALCULADOS_DLT = "prazos.calculados.dlt";

    @Bean
    @ServiceConnection
    KafkaContainer kafkaContainer() {
        return new KafkaContainer(DockerImageName.parse(IMAGEM_KAFKA));
    }

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse(IMAGEM_POSTGRES));
    }

    @Bean
    NewTopic topicoPublicacoes() {
        return new NewTopic(TOPICO_PUBLICACOES, PARTICOES, (short) 1);
    }

    @Bean
    NewTopic topicoPublicacoesDlt() {
        return new NewTopic(TOPICO_PUBLICACOES_DLT, PARTICOES, (short) 1);
    }

    @Bean
    NewTopic topicoPrazosCalculados() {
        return new NewTopic(TOPICO_PRAZOS_CALCULADOS, PARTICOES, (short) 1);
    }

    @Bean
    NewTopic topicoPrazosCalculadosDlt() {
        return new NewTopic(TOPICO_PRAZOS_CALCULADOS_DLT, PARTICOES, (short) 1);
    }
}
