package com.monitordeprazos.notificacao;

import static com.monitordeprazos.notificacao.RelogioDeTeste.HOJE;
import static com.monitordeprazos.notificacao.TestcontainersConfiguration.TOPICO_PRAZOS_CALCULADOS;
import static com.monitordeprazos.notificacao.TestcontainersConfiguration.TOPICO_PRAZOS_CALCULADOS_DLT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.monitordeprazos.notificacao.EventosDeTeste.PrazoCalculadoDeTeste;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Consumo de prazos.calculados até o cliente SSE, com Kafka e Postgres reais.
 */
class PrazoCalculadoKafkaIntegracaoTest extends TesteDeIntegracao {

    private static final Duration ESPERA = Duration.ofSeconds(30);

    private final int porta;
    private final KafkaTemplate<String, String> kafka;
    private final ConsumerFactory<String, String> consumerFactory;
    private final JdbcClient jdbc;
    private final FalhasControladas falhas;
    private final JsonMapper jsonMapper;

    private ClienteSse cliente;

    PrazoCalculadoKafkaIntegracaoTest(@LocalServerPort int porta, KafkaTemplate<String, String> kafka,
            ConsumerFactory<String, String> consumerFactory, JdbcClient jdbc, FalhasControladas falhas,
            JsonMapper jsonMapper) {
        this.porta = porta;
        this.kafka = kafka;
        this.consumerFactory = consumerFactory;
        this.jdbc = jdbc;
        this.falhas = falhas;
        this.jsonMapper = jsonMapper;
    }

    @BeforeEach
    void conectarClienteSse() throws Exception {
        cliente = ClienteSse.conectar(porta);
    }

    @AfterEach
    void desconectarClienteSse() {
        cliente.close();
    }

    @Test
    void eventoPublicadoViraPrazoMonitoradoEChegaAoClienteSse() throws Exception {
        var evento = EventosDeTeste.prazoCalculado(NumerosCnj.novo(), HOJE.plusDays(2));

        publicar(evento);

        await().atMost(ESPERA).until(() -> !cliente.eventosComId(evento.eventId()).isEmpty());
        var recebido = cliente.eventosComId(evento.eventId()).getFirst();
        assertThat(recebido.nome()).isEqualTo("prazo-monitorado");
        JsonNode dados = jsonMapper.readTree(recebido.dados());
        assertThat(dados.path("prazoId").stringValue()).isEqualTo(evento.prazoId().toString());
        assertThat(dados.path("numeroProcesso").stringValue()).isEqualTo(evento.numeroProcesso());
        assertThat(dados.path("vencimento").stringValue()).isEqualTo(HOJE.plusDays(2).toString());
        assertThat(dados.path("urgencia").stringValue()).isEqualTo("CRITICO");
        assertThat(dados.path("diasCorridosAteVencimento").intValue()).isEqualTo(2);
        assertThat(dados.path("diasDesconsiderados")).hasSize(2);
        assertThat(cliente.contentType()).startsWith("text/event-stream");
        assertThat(prazosGravados(evento)).isEqualTo(1);
        assertThat(eventosProcessados(evento.eventId())).isEqualTo(1);
    }

    @Test
    void mesmoEventoDuasVezesGeraUmRegistroEUmEnvio() throws Exception {
        String processo = NumerosCnj.novo();
        var evento = EventosDeTeste.prazoCalculado(processo, HOJE.plusDays(10));
        var sentinela = EventosDeTeste.prazoCalculado(processo, HOJE.plusDays(11));

        publicar(evento);
        publicar(evento);
        // Mesma chave, mesma partição: quando a sentinela chega, as duas cópias já foram processadas.
        publicar(sentinela);

        await().atMost(ESPERA).until(() -> !cliente.eventosComId(sentinela.eventId()).isEmpty());
        assertThat(cliente.eventosComId(evento.eventId())).hasSize(1);
        assertThat(prazosGravados(evento)).isEqualTo(1);
        assertThat(eventosProcessados(evento.eventId())).isEqualTo(1);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mensagensInvalidas")
    void mensagemInvalidaVaiDiretoParaADltSemNovaTentativa(String caso, String mensagem, Optional<UUID> prazoId)
            throws Exception {
        String processo = NumerosCnj.novo();
        int chamadasAntes = falhas.chamadas(processo);

        kafka.send(TOPICO_PRAZOS_CALCULADOS, processo, mensagem).get();

        await().atMost(ESPERA).until(() -> naDlt(mensagem).isPresent());
        ConsumerRecord<String, String> morta = naDlt(mensagem).orElseThrow();
        assertThat(morta.key()).isEqualTo(processo);
        assertThat(cabecalho(morta, KafkaHeaders.DLT_ORIGINAL_TOPIC)).isEqualTo(TOPICO_PRAZOS_CALCULADOS);
        assertThat(cabecalho(morta, KafkaHeaders.DLT_EXCEPTION_FQCN)).isNotBlank();
        assertThat(falhas.chamadas(processo)).isEqualTo(chamadasAntes);
        prazoId.ifPresent(id -> assertThat(jdbc.sql("select count(*) from prazos_monitorados where prazo_id = ?")
                .param(id).query(Long.class).single()).isZero());
        assertThat(cliente.eventos()).noneMatch(evento -> mensagem.contains(String.valueOf(evento.id())));
    }

    static List<Arguments> mensagensInvalidas() {
        var versaoDesconhecida = EventosDeTeste.prazoCalculado(NumerosCnj.novo(), HOJE.plusDays(3), 2);
        var datasForaDeOrdem = EventosDeTeste.prazoCalculado(NumerosCnj.novo(), HOJE.plusDays(3));
        String vencimento = "\"vencimento\": \"" + HOJE.plusDays(3) + "\"";
        return List.of(
                Arguments.of("JSON malformado", "{\"eventId\": \"" + UUID.randomUUID() + "\", ", Optional.empty()),
                Arguments.of("envelope sem payload", """
                        {"eventId": "%s", "eventType": "PrazoCalculado", "eventVersion": 1,
                         "occurredAt": "2026-12-10T14:59:00Z"}
                        """.formatted(UUID.randomUUID()), Optional.empty()),
                Arguments.of("eventVersion desconhecida", versaoDesconhecida.json(),
                        Optional.of(versaoDesconhecida.prazoId())),
                Arguments.of("vencimento antes do início da contagem",
                        datasForaDeOrdem.json().replace(vencimento, "\"vencimento\": \"2020-01-01\""),
                        Optional.of(datasForaDeOrdem.prazoId())));
    }

    @Test
    void falhaNoMeioDaTransacaoNaoEnviaNadaPeloSseEANovaTentativaEnviaUmaVez() throws Exception {
        var evento = EventosDeTeste.prazoCalculado(NumerosCnj.novo(), HOJE.plusDays(4));
        falhas.falharVezes(evento.numeroProcesso(), 1);

        publicar(evento);

        await().atMost(ESPERA).until(() -> !cliente.eventosComId(evento.eventId()).isEmpty());
        assertThat(falhas.chamadas(evento.numeroProcesso())).isEqualTo(2);
        assertThat(cliente.eventosComId(evento.eventId())).hasSize(1);
        assertThat(prazosGravados(evento)).isEqualTo(1);
        assertThat(eventosProcessados(evento.eventId())).isEqualTo(1);
    }

    @Test
    void falhaNoMeioDaTransacaoEmTodasAsTentativasTerminaNaDltSemNadaNoSseNemNoBanco() throws Exception {
        String processo = NumerosCnj.novo();
        var evento = EventosDeTeste.prazoCalculado(processo, HOJE.plusDays(4));
        var sentinela = EventosDeTeste.prazoCalculado(processo, HOJE.plusDays(5));
        falhas.falharVezes(processo, 100);

        publicar(evento);

        await().atMost(ESPERA).until(() -> naDlt(evento.json()).isPresent());
        assertThat(cabecalho(naDlt(evento.json()).orElseThrow(), KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN))
                .isEqualTo(FalhasControladas.FalhaNoMeioDaTransacao.class.getName());
        assertThat(falhas.chamadas(processo)).isEqualTo(3);

        falhas.falharVezes(processo, 0);
        publicar(sentinela);
        await().atMost(ESPERA).until(() -> !cliente.eventosComId(sentinela.eventId()).isEmpty());
        assertThat(cliente.eventosComId(evento.eventId())).isEmpty();
        assertThat(prazosGravados(evento)).isZero();
        assertThat(eventosProcessados(evento.eventId())).isZero();
    }

    @Test
    void heartbeatMantemAConexaoViva() {
        await().atMost(ESPERA).until(() -> cliente.comentarios().contains("heartbeat"));
    }

    private void publicar(PrazoCalculadoDeTeste evento) throws Exception {
        kafka.send(TOPICO_PRAZOS_CALCULADOS, evento.numeroProcesso(), evento.json()).get();
    }

    private long prazosGravados(PrazoCalculadoDeTeste evento) {
        return jdbc.sql("select count(*) from prazos_monitorados where prazo_id = ?")
                .param(evento.prazoId()).query(Long.class).single();
    }

    private long eventosProcessados(UUID eventId) {
        return jdbc.sql("select count(*) from eventos_processados where event_id = ?")
                .param(eventId).query(Long.class).single();
    }

    private Optional<ConsumerRecord<String, String>> naDlt(String mensagem) {
        return LeitorDeTopico.lerTudo(consumerFactory, TOPICO_PRAZOS_CALCULADOS_DLT).stream()
                .filter(registro -> mensagem.equals(registro.value()))
                .findFirst();
    }

    private static String cabecalho(ConsumerRecord<String, String> registro, String nome) {
        Header cabecalho = registro.headers().lastHeader(nome);
        return cabecalho == null ? null : new String(cabecalho.value(), StandardCharsets.UTF_8);
    }
}
