package com.monitordeprazos.prazos.adapter.out.kafka;

import static com.monitordeprazos.prazos.TestcontainersConfiguration.TOPICO_PRAZOS_CALCULADOS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.monitordeprazos.prazos.LeitorDeTopico;
import com.monitordeprazos.prazos.NumerosCnj;
import com.monitordeprazos.prazos.TesteDeIntegracao;
import com.monitordeprazos.prazos.application.port.out.PrazoCalculado;
import com.monitordeprazos.prazos.application.port.out.RegistroDeEventos;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Relay da outbox com Kafka e Postgres reais. O relay agendado roda durante todos os testes;
 * os testes de concorrência e de ordem somam a ele relays extras chamados em paralelo.
 */
class OutboxRelayIntegracaoTest extends TesteDeIntegracao {

    private static final Duration ESPERA = Duration.ofSeconds(30);

    private final RestClient api;
    private final JdbcClient jdbc;
    private final ConsumerFactory<String, String> consumerFactory;
    private final JsonMapper jsonMapper;
    private final RegistroDeEventos registroDeEventos;
    private final TransactionTemplate transacao;
    private final OutboxRelay relay;
    private final OutboxRelay outroRelay;
    private final OutboxLimpeza limpeza;
    private final OutboxJpaRepository repository;
    private final Clock clock;
    private final MeterRegistry metricas;
    private final KafkaContainer kafkaContainer;

    OutboxRelayIntegracaoTest(@LocalServerPort int porta, JdbcClient jdbc,
            ConsumerFactory<String, String> consumerFactory, JsonMapper jsonMapper,
            RegistroDeEventos registroDeEventos, TransactionTemplate transacao, OutboxRelay relay,
            OutboxLimpeza limpeza, OutboxJpaRepository repository, KafkaTemplate<String, String> kafka, Clock clock,
            OutboxProperties properties, MeterRegistry metricas, KafkaContainer kafkaContainer) {
        this.api = RestClient.builder()
                .baseUrl("http://localhost:" + porta)
                .defaultStatusHandler(status -> true, (requisicao, resposta) -> {
                })
                .build();
        this.jdbc = jdbc;
        this.consumerFactory = consumerFactory;
        this.jsonMapper = jsonMapper;
        this.registroDeEventos = registroDeEventos;
        this.transacao = transacao;
        this.relay = relay;
        this.outroRelay = new OutboxRelay(repository, kafka, transacao, jsonMapper, clock, properties);
        this.limpeza = limpeza;
        this.repository = repository;
        this.clock = clock;
        this.metricas = metricas;
        this.kafkaContainer = kafkaContainer;
    }

    @Test
    void postGeraExatamenteUmaMensagemComEnvelopeValidoEMarcaALinhaComoPublicada() {
        String processo = NumerosCnj.novo();

        ResponseEntity<Map> resposta = postar(processo);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String prazoId = (String) resposta.getBody().get("id");
        aguardarStatus(processo, "PUBLICADO");
        Map<String, Object> linha = linhaDaOutbox(processo);
        assertThat(linha.get("publicado_em")).isNotNull();
        assertThat(linha.get("tentativas")).isEqualTo(0);

        List<ConsumerRecord<String, String>> mensagens = mensagensDoProcesso(processo);
        assertThat(mensagens).hasSize(1);
        JsonNode envelope = jsonMapper.readTree(mensagens.getFirst().value());
        assertThat(envelope.propertyNames()).containsExactly(
                "eventId", "eventType", "eventVersion", "occurredAt", "payload");
        assertThat(envelope.get("eventId").stringValue()).isEqualTo(linha.get("id").toString());
        assertThat(envelope.get("eventType").stringValue()).isEqualTo("PrazoCalculado");
        assertThat(envelope.get("eventVersion").intValue()).isEqualTo(1);
        assertThat(Instant.parse(envelope.get("occurredAt").stringValue())).isEqualTo(
                jdbc.sql("select ocorrido_em from outbox where chave_particao = ?").param(processo)
                        .query(OffsetDateTime.class).single().toInstant());
        JsonNode payload = envelope.get("payload");
        assertThat(payload.get("prazoId").stringValue()).isEqualTo(prazoId);
        assertThat(payload.get("numeroProcesso").stringValue()).isEqualTo(processo);
        assertThat(payload.get("vencimento").stringValue()).isEqualTo(resposta.getBody().get("vencimento"));
        assertThat(payload.get("diasUteis").intValue()).isEqualTo(15);
        assertThat(payload.get("diasDesconsiderados").isArray()).isTrue();
    }

    @Test
    void comOKafkaForaDoArOPostFuncionaEOEventoSaiQuandoOKafkaVolta() {
        String processo = NumerosCnj.novo();
        var saudeComLimiteCurto = new OutboxHealthIndicator(repository, clock, Duration.ofSeconds(1));
        var docker = DockerClientFactory.instance().client();

        docker.pauseContainerCmd(kafkaContainer.getContainerId()).exec();
        try {
            ResponseEntity<Map> resposta = postar(processo);

            assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(jdbc.sql("select count(*) from prazos where numero_processo = ?").param(processo)
                    .query(Long.class).single()).isEqualTo(1);
            await().atMost(ESPERA).untilAsserted(() -> {
                Map<String, Object> linha = linhaDaOutbox(processo);
                assertThat(linha.get("status")).isEqualTo("PENDENTE");
                assertThat((Integer) linha.get("tentativas")).isGreaterThanOrEqualTo(1);
                assertThat(linha.get("ultimo_erro")).isNotNull();
            });
            await().atMost(ESPERA).untilAsserted(() ->
                    assertThat(saudeComLimiteCurto.health().getStatus()).isEqualTo(Status.DOWN));
            assertThat(metricas.get(OutboxMetricas.PENDENTES).gauge().value()).isGreaterThanOrEqualTo(1);
            assertThat(metricas.get(OutboxMetricas.IDADE_DA_MAIS_ANTIGA).timeGauge().value())
                    .isGreaterThan(0);
        } finally {
            docker.unpauseContainerCmd(kafkaContainer.getContainerId()).exec();
        }

        aguardarStatus(processo, "PUBLICADO");
        String eventId = linhaDaOutbox(processo).get("id").toString();
        assertThat(mensagensDoProcesso(processo))
                .as("pelo menos uma vez: uma tentativa expirada durante a pausa pode ter chegado ao broker")
                .isNotEmpty()
                .extracting(this::eventId).containsOnly(eventId);
        await().atMost(ESPERA).untilAsserted(() ->
                assertThat(saudeComLimiteCurto.health().getStatus()).isEqualTo(Status.UP));
    }

    @Test
    void relaysConcorrentesNaoPublicamAMesmaLinhaDuasVezes() throws Exception {
        List<PrazoCalculado> eventos = new ArrayList<>();
        Instant base = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        for (int i = 0; i < 100; i++) {
            eventos.add(evento(NumerosCnj.novo(), base.plusMillis(i)));
        }
        registrar(eventos);
        Set<String> ids = ids(eventos);

        List<Integer> publicadasPorRelay = rodarRelaysEmParalelo(ids, relay, relay, outroRelay, outroRelay);

        assertThat(publicadasPorRelay.stream().filter(n -> n > 0).count())
                .as("mais de um relay publicou linhas").isGreaterThan(1);
        Map<String, Long> mensagensPorEvento = LeitorDeTopico.lerTudo(consumerFactory, TOPICO_PRAZOS_CALCULADOS)
                .stream()
                .map(registro -> jsonMapper.readTree(registro.value()).get("eventId").stringValue())
                .filter(ids::contains)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        assertThat(mensagensPorEvento).hasSize(100);
        assertThat(mensagensPorEvento.values()).containsOnly(1L);
    }

    @Test
    void linhaQueEsgotaAsTentativasViraFalhaENaoBloqueiaAsSeguintes() {
        String processo = NumerosCnj.novo();
        String outroProcesso = NumerosCnj.novo();
        UUID grande = UUID.randomUUID();
        UUID seguinteDoMesmoProcesso = UUID.randomUUID();
        UUID deOutroProcesso = UUID.randomUUID();
        Instant base = Instant.now();
        transacao.executeWithoutResult(status -> {
            inserirLinha(grande, processo, base, "jsonb_build_object('texto', repeat('x', 1200000))");
            inserirLinha(seguinteDoMesmoProcesso, processo, base.plusMillis(1), "'{\"ordem\": 2}'::jsonb");
            inserirLinha(deOutroProcesso, outroProcesso, base.plusMillis(2), "'{\"ordem\": 3}'::jsonb");
        });

        await().atMost(ESPERA).untilAsserted(() -> {
            Map<String, Object> linha = linhaPorId(grande);
            assertThat(linha.get("status")).isEqualTo("FALHA");
            assertThat(linha.get("tentativas")).isEqualTo(5);
            assertThat(linha.get("falhou_em")).isNotNull();
            assertThat((String) linha.get("ultimo_erro")).contains("RecordTooLargeException");
        });
        await().atMost(ESPERA).untilAsserted(() -> {
            assertThat(linhaPorId(seguinteDoMesmoProcesso).get("status")).isEqualTo("PUBLICADO");
            assertThat(linhaPorId(deOutroProcesso).get("status")).isEqualTo("PUBLICADO");
        });
        assertThat(metricas.get(OutboxMetricas.FALHAS).gauge().value()).isGreaterThanOrEqualTo(1);
        assertThat(mensagensDoProcesso(processo)).extracting(this::eventId)
                .containsExactly(seguinteDoMesmoProcesso.toString());
    }

    @Test
    void eventosDoMesmoProcessoSaemNaOrdemDeOcorrencia() throws Exception {
        String processoA = NumerosCnj.novo();
        String processoB = NumerosCnj.novo();
        List<PrazoCalculado> eventosA = new ArrayList<>();
        List<PrazoCalculado> eventosB = new ArrayList<>();
        Instant base = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        for (int i = 0; i < 15; i++) {
            eventosA.add(evento(processoA, base.plusMillis(2L * i)));
            eventosB.add(evento(processoB, base.plusMillis(2L * i + 1)));
        }
        List<PrazoCalculado> todos = new ArrayList<>(eventosA);
        todos.addAll(eventosB);
        registrar(todos);

        rodarRelaysEmParalelo(ids(todos), relay, outroRelay, relay);

        assertThat(mensagensDoProcesso(processoA)).extracting(this::eventId)
                .containsExactlyElementsOf(eventosA.stream().map(e -> e.eventId().toString()).toList());
        assertThat(mensagensDoProcesso(processoB)).extracting(this::eventId)
                .containsExactlyElementsOf(eventosB.stream().map(e -> e.eventId().toString()).toList());
    }

    @Test
    void limpezaApagaSoAsPublicadasHaMaisTempoQueARetencao() {
        String processo = NumerosCnj.novo();
        UUID antiga = UUID.randomUUID();
        UUID recente = UUID.randomUUID();
        UUID falhaAntiga = UUID.randomUUID();
        Instant oitoDiasAtras = Instant.now().minus(Duration.ofDays(8));
        transacao.executeWithoutResult(status -> {
            inserirLinha(antiga, processo, oitoDiasAtras, "'{}'::jsonb");
            inserirLinha(recente, processo, oitoDiasAtras.plusMillis(1), "'{}'::jsonb");
            inserirLinha(falhaAntiga, processo, oitoDiasAtras.plusMillis(2), "'{}'::jsonb");
            jdbc.sql("update outbox set status = 'PUBLICADO', publicado_em = ? where id = ?")
                    .params(utc(oitoDiasAtras), antiga).update();
            jdbc.sql("update outbox set status = 'PUBLICADO', publicado_em = now() where id = ?")
                    .param(recente).update();
            jdbc.sql("update outbox set status = 'FALHA', falhou_em = ?, tentativas = 5 where id = ?")
                    .params(utc(oitoDiasAtras), falhaAntiga).update();
        });

        assertThat(limpeza.apagarPublicadasAntigas()).isGreaterThanOrEqualTo(1);

        assertThat(jdbc.sql("select id from outbox where id in (?, ?, ?)").params(antiga, recente, falhaAntiga)
                .query(UUID.class).list()).containsExactlyInAnyOrder(recente, falhaAntiga);
    }

    private List<Integer> rodarRelaysEmParalelo(Set<String> ids, OutboxRelay... relays) throws Exception {
        var largada = new CountDownLatch(1);
        List<Future<Integer>> resultados = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(relays.length)) {
            for (OutboxRelay umRelay : relays) {
                Callable<Integer> tarefa = () -> {
                    largada.await();
                    int publicadas = 0;
                    Instant limite = Instant.now().plus(ESPERA);
                    while (pendentes(ids) > 0 && Instant.now().isBefore(limite)) {
                        publicadas += umRelay.publicarLote();
                    }
                    return publicadas;
                };
                resultados.add(executor.submit(tarefa));
            }
            largada.countDown();
        }
        List<Integer> publicadas = new ArrayList<>();
        for (Future<Integer> resultado : resultados) {
            publicadas.add(resultado.get());
        }
        assertThat(pendentes(ids)).as("linhas ainda pendentes").isZero();
        return publicadas;
    }

    private long pendentes(Set<String> ids) {
        return jdbc.sql("select count(*) from outbox where status <> 'PUBLICADO' and id::text in (:ids)")
                .param("ids", ids).query(Long.class).single();
    }

    private void registrar(List<PrazoCalculado> eventos) {
        transacao.executeWithoutResult(status -> eventos.forEach(registroDeEventos::registrar));
    }

    private static Set<String> ids(List<PrazoCalculado> eventos) {
        return eventos.stream().map(evento -> evento.eventId().toString()).collect(Collectors.toSet());
    }

    private static PrazoCalculado evento(String processo, Instant ocorridoEm) {
        LocalDate dia = LocalDate.of(2026, 3, 9);
        return new PrazoCalculado(UUID.randomUUID(), ocorridoEm, new PrazoCalculado.Payload(
                UUID.randomUUID(), processo, dia, dia.plusDays(1), dia.plusDays(2), dia.plusDays(8), 5, List.of()));
    }

    private void inserirLinha(UUID id, String processo, Instant ocorridoEm, String payloadSql) {
        jdbc.sql("""
                insert into outbox (id, tipo_agregado, id_agregado, tipo_evento, versao_evento, chave_particao,
                    payload, ocorrido_em)
                values (?, 'Prazo', ?, 'PrazoCalculado', 1, ?, %s, ?)
                """.formatted(payloadSql))
                .params(id, id.toString(), processo, utc(ocorridoEm))
                .update();
    }

    private static OffsetDateTime utc(Instant instante) {
        return instante.atOffset(ZoneOffset.UTC);
    }

    private ResponseEntity<Map> postar(String processo) {
        return api.post().uri("/api/publicacoes")
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("numeroProcesso", processo, "dataDisponibilizacao", "2026-03-09", "prazoEmDias", 15))
                .retrieve()
                .toEntity(Map.class);
    }

    private void aguardarStatus(String processo, String status) {
        await().atMost(ESPERA).untilAsserted(() ->
                assertThat(linhaDaOutbox(processo).get("status")).isEqualTo(status));
    }

    private Map<String, Object> linhaDaOutbox(String processo) {
        return jdbc.sql("select * from outbox where chave_particao = ?").param(processo).query().singleRow();
    }

    private Map<String, Object> linhaPorId(UUID id) {
        return jdbc.sql("select * from outbox where id = ?").param(id).query().singleRow();
    }

    private List<ConsumerRecord<String, String>> mensagensDoProcesso(String processo) {
        return LeitorDeTopico.lerTudo(consumerFactory, TOPICO_PRAZOS_CALCULADOS).stream()
                .filter(registro -> processo.equals(registro.key()))
                .toList();
    }

    private String eventId(ConsumerRecord<String, String> registro) {
        return jsonMapper.readTree(registro.value()).get("eventId").stringValue();
    }
}
