package com.monitordeprazos.notificacao;

import static com.monitordeprazos.notificacao.RelogioDeTeste.HOJE;
import static com.monitordeprazos.notificacao.TestcontainersConfiguration.TOPICO_PRAZOS_CALCULADOS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.monitordeprazos.notificacao.EventosDeTeste.PrazoCalculadoDeTeste;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;

/**
 * Um cliente SSE que não lê o stream não segura o consumidor Kafka nem os outros clientes.
 */
class ClienteSseLentoIntegracaoTest extends TesteDeIntegracao {

    private static final int EVENTOS = 40;
    private static final int DIAS_POR_EVENTO = 300;

    /**
     * Bem menor que o tempo de escrita do Tomcat, que é o que um envio síncrono esperaria pelo cliente lento.
     */
    private static final Duration ESPERA = Duration.ofSeconds(15);

    private final int porta;
    private final KafkaTemplate<String, String> kafka;
    private final JdbcClient jdbc;
    private final MeterRegistry metricas;

    ClienteSseLentoIntegracaoTest(@LocalServerPort int porta, KafkaTemplate<String, String> kafka, JdbcClient jdbc,
            MeterRegistry metricas) {
        this.porta = porta;
        this.kafka = kafka;
        this.jdbc = jdbc;
        this.metricas = metricas;
    }

    @Test
    void clienteQueNaoLeEDesconectadoEOConsumoSegueNormal() throws Exception {
        double desconexoesAntes = desconexoesPorFilaCheia();
        String processo = NumerosCnj.novo();
        List<PrazoCalculadoDeTeste> eventos = IntStream.range(0, EVENTOS)
                .mapToObj(i -> EventosDeTeste.prazoCalculadoGrande(processo, HOJE.plusDays(10 + i), DIAS_POR_EVENTO))
                .toList();

        try (var normal = ClienteSse.conectar(porta); var lento = ClienteQueNaoLe.conectar(porta)) {
            for (PrazoCalculadoDeTeste evento : eventos) {
                kafka.send(TOPICO_PRAZOS_CALCULADOS, processo, evento.json());
            }
            kafka.flush();

            await().atMost(ESPERA).until(() -> eventos.stream()
                    .allMatch(evento -> normal.eventosComId(evento.eventId()).size() == 1));
            assertThat(jdbc.sql("select count(*) from prazos_monitorados where numero_processo = ?")
                    .param(processo).query(Long.class).single()).isEqualTo(EVENTOS);
            await().atMost(ESPERA).until(() -> desconexoesPorFilaCheia() > desconexoesAntes);
        }
    }

    private double desconexoesPorFilaCheia() {
        var contador = metricas.find("notificacao.sse.desconexoes").tag("motivo", "fila-cheia").counter();
        return contador == null ? 0 : contador.count();
    }
}
