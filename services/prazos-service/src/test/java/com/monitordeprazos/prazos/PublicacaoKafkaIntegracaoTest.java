package com.monitordeprazos.prazos;

import static com.monitordeprazos.prazos.TestcontainersConfiguration.TOPICO_PUBLICACOES;
import static com.monitordeprazos.prazos.TestcontainersConfiguration.TOPICO_PUBLICACOES_DLT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.monitordeprazos.prazos.application.port.in.Canal;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoCommand;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoUseCase;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;

/**
 * Publicação pelo tópico publicacoes.recebidas, com Kafka e Postgres reais.
 */
class PublicacaoKafkaIntegracaoTest extends TesteDeIntegracao {

    private static final Duration ESPERA = Duration.ofSeconds(30);
    private static final String GRUPO = "prazos-service";

    private final KafkaTemplate<String, String> kafka;
    private final KafkaAdmin kafkaAdmin;
    private final ConsumerFactory<String, String> consumerFactory;
    private final JdbcClient jdbc;
    private final FalhasControladas falhas;
    private final RegistrarPublicacaoUseCase registrarPublicacao;

    private Consumer<String, String> leitorDaDlt;
    private final List<ConsumerRecord<String, String>> lidosDaDlt = new CopyOnWriteArrayList<>();

    PublicacaoKafkaIntegracaoTest(KafkaTemplate<String, String> kafka, KafkaAdmin kafkaAdmin,
            ConsumerFactory<String, String> consumerFactory, JdbcClient jdbc, FalhasControladas falhas,
            RegistrarPublicacaoUseCase registrarPublicacao) {
        this.kafka = kafka;
        this.kafkaAdmin = kafkaAdmin;
        this.consumerFactory = consumerFactory;
        this.jdbc = jdbc;
        this.falhas = falhas;
        this.registrarPublicacao = registrarPublicacao;
    }

    @BeforeEach
    void abrirLeitorDaDlt() {
        leitorDaDlt = consumerFactory.createConsumer("leitor-dlt-" + UUID.randomUUID(), "leitor-dlt");
        leitorDaDlt.subscribe(List.of(TOPICO_PUBLICACOES_DLT));
    }

    @AfterEach
    void fecharLeitorDaDlt() {
        leitorDaDlt.close();
    }

    @Test
    void mensagemNoTopicoGeraOPrazoNoBanco() throws Exception {
        String processo = NumerosCnj.novo();
        String eventId = UUID.randomUUID().toString();

        RecordMetadata enviado = enviar(processo, envelope(eventId, processo, "2026-03-09", 15));

        await().atMost(ESPERA).untilAsserted(() ->
                assertThat(contar("select count(*) from prazos where numero_processo = ?", processo)).isEqualTo(1));
        aguardarOffsetConfirmado(enviado);
        assertThat(jdbc.sql("""
                select p.vencimento from prazos p join chaves_idempotencia c on c.prazo_id = p.id where c.chave = ?
                """).param(eventId).query(String.class).single()).isEqualTo("2026-03-31");
        assertThat(contar("select count(*) from outbox where chave_particao = ?", processo)).isEqualTo(1);
    }

    @Test
    void mesmaMensagemEnviadaDuasVezesGeraUmPrazo() throws Exception {
        String processo = NumerosCnj.novo();
        String mensagem = envelope(UUID.randomUUID().toString(), processo, "2026-03-09", 15);

        enviar(processo, mensagem);
        RecordMetadata segunda = enviar(processo, mensagem);

        aguardarOffsetConfirmado(segunda);
        assertThat(falhas.chamadas(processo)).as("as duas mensagens foram processadas").isEqualTo(2);
        assertThat(contar("select count(*) from prazos where numero_processo = ?", processo)).isEqualTo(1);
        assertThat(contar("select count(*) from outbox where chave_particao = ?", processo)).isEqualTo(1);
    }

    @Test
    void eventIdReutilizadoComOutroConteudoVaiParaADltSemRetry() throws Exception {
        String processo = NumerosCnj.novo();
        String eventId = UUID.randomUUID().toString();
        RecordMetadata original = enviar(processo, envelope(eventId, processo, "2026-03-09", 15));
        aguardarOffsetConfirmado(original);

        RecordMetadata reuso = enviar(processo, envelope(eventId, processo, "2026-03-09", 10));

        ConsumerRecord<String, String> naDlt = aguardarNaDlt(processo);
        assertThat(naDlt.value()).contains("\"prazoEmDias\": 10");
        assertThat(cabecalho(naDlt, KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN))
                .hasValue("com.monitordeprazos.prazos.adapter.in.kafka.EventIdReutilizadoException");
        aguardarOffsetConfirmado(reuso);
        assertThat(falhas.chamadas(processo)).as("sem retry").isEqualTo(2);
        assertThat(contar("select count(*) from prazos where numero_processo = ?", processo)).isEqualTo(1);
    }

    @Test
    void mesmaChaveNaApiENoKafkaGeraPrazosSeparados() throws Exception {
        String processo = NumerosCnj.novo();
        String chave = UUID.randomUUID().toString();
        registrarPublicacao.registrar(new RegistrarPublicacaoCommand(
                Canal.API, chave, processo, LocalDate.parse("2026-03-09"), 15));

        RecordMetadata enviado = enviar(processo, envelope(chave, processo, "2026-03-09", 15));

        aguardarOffsetConfirmado(enviado);
        assertThat(contar("select count(*) from prazos where numero_processo = ?", processo)).isEqualTo(2);
        assertThat(jdbc.sql("select canal from chaves_idempotencia where chave = ? order by canal").param(chave)
                .query(String.class).list()).containsExactly("API", "KAFKA");
    }

    @Test
    void mensagemMalformadaVaiParaADltSemRetryESemPrazo() throws Exception {
        String chave = "malformada-" + UUID.randomUUID();
        long prazosAntes = contar("select count(*) from prazos");

        RecordMetadata enviado = enviar(chave, "{isto não é json");

        ConsumerRecord<String, String> naDlt = aguardarNaDlt(chave);
        assertThat(naDlt.value()).isEqualTo("{isto não é json");
        assertThat(cabecalho(naDlt, KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN))
                .hasValue("com.monitordeprazos.prazos.adapter.in.kafka.MensagemInvalidaException");
        assertThat(cabecalho(naDlt, KafkaHeaders.DLT_ORIGINAL_OFFSET)).isPresent();
        aguardarOffsetConfirmado(enviado);
        assertThat(contar("select count(*) from prazos")).isEqualTo(prazosAntes);
    }

    /**
     * Art. 1º da Resolução CNJ 65/2008: número com dígito verificador errado é violação de regra de negócio.
     */
    @Test
    void numeroCnjInvalidoVaiParaADltSemRetryESemPrazo() throws Exception {
        String processo = NumerosCnj.comDigitoInvalido();
        String eventId = UUID.randomUUID().toString();

        RecordMetadata enviado = enviar(processo, envelope(eventId, processo, "2026-03-09", 15));

        ConsumerRecord<String, String> naDlt = aguardarNaDlt(processo);
        assertThat(cabecalho(naDlt, KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN))
                .hasValue("com.monitordeprazos.prazos.domain.model.NumeroProcessoInvalidoException");
        aguardarOffsetConfirmado(enviado);
        assertThat(falhas.chamadas(processo)).as("sem retry").isEqualTo(1);
        assertThat(contar("select count(*) from prazos where numero_processo = ?", processo)).isZero();
        assertThat(contar("select count(*) from chaves_idempotencia where chave = ?", eventId)).isZero();
    }

    @Test
    void falhaTransitoriaTemRetryEDepoisGeraOPrazo() throws Exception {
        String processo = NumerosCnj.novo();
        falhas.falharVezes(processo, 2);

        RecordMetadata enviado = enviar(processo, envelope(UUID.randomUUID().toString(), processo, "2026-03-09", 15));

        await().atMost(ESPERA).untilAsserted(() ->
                assertThat(contar("select count(*) from prazos where numero_processo = ?", processo)).isEqualTo(1));
        aguardarOffsetConfirmado(enviado);
        assertThat(falhas.chamadas(processo)).isEqualTo(3);
    }

    @Test
    void falhaTransitoriaQuePersisteVaiParaADltDepoisDasTentativas() throws Exception {
        String processo = NumerosCnj.novo();
        falhas.falharVezes(processo, Integer.MAX_VALUE);

        RecordMetadata enviado = enviar(processo, envelope(UUID.randomUUID().toString(), processo, "2026-03-09", 15));

        ConsumerRecord<String, String> naDlt = aguardarNaDlt(processo);
        assertThat(cabecalho(naDlt, KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN))
                .hasValue(FalhasControladas.FalhaTransitoriaSimulada.class.getName());
        aguardarOffsetConfirmado(enviado);
        assertThat(falhas.chamadas(processo)).as("primeira entrega e duas novas tentativas").isEqualTo(3);
        assertThat(contar("select count(*) from prazos where numero_processo = ?", processo)).isZero();
    }

    private RecordMetadata enviar(String chave, String mensagem) throws Exception {
        return kafka.send(TOPICO_PUBLICACOES, chave, mensagem).get().getRecordMetadata();
    }

    /**
     * Espera o grupo do prazos-service confirmar o offset seguinte ao da mensagem, o que só acontece
     * depois do processamento ou do envio para a DLT.
     */
    private void aguardarOffsetConfirmado(RecordMetadata enviado) {
        var particao = new TopicPartition(enviado.topic(), enviado.partition());
        try (Admin admin = Admin.create(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                kafkaAdmin.getConfigurationProperties().get(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG)))) {
            await().atMost(ESPERA).untilAsserted(() -> {
                Map<TopicPartition, OffsetAndMetadata> offsets =
                        admin.listConsumerGroupOffsets(GRUPO).partitionsToOffsetAndMetadata().get();
                assertThat(offsets.get(particao)).isNotNull();
                assertThat(offsets.get(particao).offset()).isGreaterThan(enviado.offset());
            });
        }
    }

    private ConsumerRecord<String, String> aguardarNaDlt(String chave) {
        return await().atMost(ESPERA).until(() -> {
            leitorDaDlt.poll(Duration.ofMillis(200)).forEach(lidosDaDlt::add);
            return lidosDaDlt.stream().filter(registro -> chave.equals(registro.key())).findFirst();
        }, Optional::isPresent).orElseThrow();
    }

    private static Optional<String> cabecalho(ConsumerRecord<String, String> registro, String nome) {
        return Optional.ofNullable(registro.headers().lastHeader(nome))
                .map(Header::value)
                .map(valor -> new String(valor, StandardCharsets.UTF_8));
    }

    private long contar(String sql, Object... parametros) {
        var consulta = jdbc.sql(sql);
        for (Object parametro : parametros) {
            consulta = consulta.param(parametro);
        }
        return consulta.query(Long.class).single();
    }

    private static String envelope(String eventId, String processo, String data, int prazo) {
        return """
                {"eventId": "%s", "eventType": "PublicacaoRecebida", "eventVersion": 1,
                 "occurredAt": "2026-03-09T10:00:00Z",
                 "payload": {"numeroProcesso": "%s", "dataDisponibilizacao": "%s", "prazoEmDias": %d}}
                """.formatted(eventId, processo, data, prazo);
    }
}
