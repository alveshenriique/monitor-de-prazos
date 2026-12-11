package com.monitordeprazos.prazos;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Base dos testes de integração. Todos usam a mesma configuração, então o Spring reaproveita
 * o contexto e os contêineres de Kafka e Postgres entre as classes de teste.
 * O retry do consumidor, os tempos do produtor e o backoff do relay são encurtados para os testes
 * de falha não demorarem.
 */
@Import({TestcontainersConfiguration.class, FalhasControladas.Config.class})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "prazos.kafka.consumidor.retry.tentativas=2",
        "prazos.kafka.consumidor.retry.intervalo-inicial=100ms",
        "prazos.kafka.consumidor.retry.intervalo-maximo=200ms",
        "spring.kafka.producer.properties.max.block.ms=2000",
        "spring.kafka.producer.properties.request.timeout.ms=1500",
        "spring.kafka.producer.properties.delivery.timeout.ms=3000",
        "prazos.outbox.relay.intervalo=100ms",
        "prazos.outbox.relay.lote=10",
        "prazos.outbox.relay.espera-confirmacao=5s",
        "prazos.outbox.relay.limite-de-tentativas=5",
        "prazos.outbox.relay.backoff.inicial=200ms",
        "prazos.outbox.relay.backoff.maximo=1s",
        "prazos.cors.origens-permitidas=http://localhost:3000, http://localhost:5173"
})
public abstract class TesteDeIntegracao {
}
