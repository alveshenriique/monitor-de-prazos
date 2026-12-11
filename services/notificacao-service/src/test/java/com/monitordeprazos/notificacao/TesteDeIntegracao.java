package com.monitordeprazos.notificacao;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Base dos testes de integração. Todos usam a mesma configuração, então o Spring reaproveita
 * o contexto e os contêineres de Kafka e Postgres entre as classes de teste.
 * O retry do consumidor, o heartbeat e a fila por cliente do SSE são encurtados para os testes não demorarem,
 * o buffer de envio dos sockets é reduzido por {@link BufferDeSocketPequeno}, e o relógio
 * fica parado em {@link RelogioDeTeste#HOJE} para a urgência não depender do dia da execução.
 */
@Import({TestcontainersConfiguration.class, FalhasControladas.Config.class, RelogioDeTeste.class,
        BufferDeSocketPequeno.class})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "notificacao.kafka.consumidor.retry.tentativas=2",
        "notificacao.kafka.consumidor.retry.intervalo-inicial=100ms",
        "notificacao.kafka.consumidor.retry.intervalo-maximo=200ms",
        "notificacao.sse.intervalo-do-heartbeat=300ms",
        "notificacao.sse.fila-por-cliente=16",
        "notificacao.cors.origens-permitidas=http://localhost:3000, http://localhost:5173"
})
public abstract class TesteDeIntegracao {
}
