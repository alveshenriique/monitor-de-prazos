package com.monitordeprazos.prazos;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Base dos testes de integração. Todos usam a mesma configuração, então o Spring reaproveita
 * o contexto e os contêineres de Kafka e Postgres entre as classes de teste.
 * O retry do consumidor é encurtado para os testes de falha transitória não demorarem.
 */
@Import({TestcontainersConfiguration.class, FalhasControladas.Config.class})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "prazos.kafka.consumidor.retry.tentativas=2",
        "prazos.kafka.consumidor.retry.intervalo-inicial=100ms",
        "prazos.kafka.consumidor.retry.intervalo-maximo=200ms"
})
public abstract class TesteDeIntegracao {
}
