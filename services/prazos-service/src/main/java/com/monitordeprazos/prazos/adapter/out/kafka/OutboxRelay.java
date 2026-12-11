package com.monitordeprazos.prazos.adapter.out.kafka;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Publica no Kafka os eventos pendentes da outbox.
 *
 * <p>Cada lote é uma transação: trava as linhas prontas com {@code FOR UPDATE SKIP LOCKED}, envia todas,
 * espera a confirmação do broker de cada uma e só então marca as confirmadas como publicadas. Uma linha que
 * falha recebe nova tentativa com backoff nos ciclos seguintes e, esgotado o limite, é marcada como falha
 * definitiva sem bloquear as demais. A entrega é pelo menos uma vez: se o serviço cair entre a confirmação
 * do broker e o commit, a linha continua pendente e é publicada de novo.
 */
@Component
class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    /**
     * Limite de lotes cheios seguidos num ciclo, para um acúmulo grande não monopolizar o agendador.
     */
    private static final int LOTES_POR_CICLO = 20;

    private record Envio(OutboxEntity linha, CompletableFuture<?> confirmacao) {
    }

    private final OutboxJpaRepository repository;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionTemplate transacao;
    private final JsonMapper jsonMapper;
    private final Clock clock;
    private final OutboxProperties properties;

    OutboxRelay(OutboxJpaRepository repository, KafkaTemplate<String, String> kafka, TransactionTemplate transacao,
            JsonMapper jsonMapper, Clock clock, OutboxProperties properties) {
        this.repository = repository;
        this.kafka = kafka;
        this.transacao = transacao;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${prazos.outbox.relay.intervalo}")
    void executarCiclo() {
        try {
            for (int i = 0; i < LOTES_POR_CICLO && publicarLote() == properties.relay().lote(); i++) {
                log.debug("Lote cheio publicado; seguindo para o próximo");
            }
        } catch (RuntimeException e) {
            log.error("Ciclo do relay da outbox interrompido; as linhas continuam pendentes", e);
        }
    }

    /**
     * Publica um lote numa transação.
     *
     * @return quantas linhas do lote foram confirmadas pelo broker
     */
    int publicarLote() {
        Integer publicadas = transacao.execute(status -> publicar(
                repository.travarProntasParaPublicacao(clock.instant(), properties.relay().lote())));
        return publicadas == null ? 0 : publicadas;
    }

    private int publicar(List<OutboxEntity> linhas) {
        List<Envio> envios = linhas.stream().map(this::enviar).toList();
        int publicadas = 0;
        for (Envio envio : envios) {
            try {
                envio.confirmacao().get(properties.relay().esperaConfirmacao().toMillis(), TimeUnit.MILLISECONDS);
                envio.linha().marcarPublicada(clock.instant());
                publicadas++;
            } catch (ExecutionException e) {
                registrarFalha(envio.linha(), e.getCause());
            } catch (TimeoutException e) {
                registrarFalha(envio.linha(), e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                registrarFalha(envio.linha(), e);
            }
        }
        return publicadas;
    }

    private Envio enviar(OutboxEntity linha) {
        try {
            var registro = new ProducerRecord<>(topico(linha), linha.getChaveParticao(), envelope(linha));
            return new Envio(linha, kafka.send(registro));
        } catch (RuntimeException e) {
            return new Envio(linha, CompletableFuture.failedFuture(e));
        }
    }

    private String topico(OutboxEntity linha) {
        String topico = properties.topicos().get(linha.getTipoEvento());
        if (topico == null) {
            throw new IllegalStateException("Nenhum tópico configurado para o evento " + linha.getTipoEvento());
        }
        return topico;
    }

    /**
     * Envelope da seção 5 do planejamento, montado a partir das colunas da linha.
     */
    private String envelope(OutboxEntity linha) {
        ObjectNode envelope = jsonMapper.createObjectNode();
        envelope.put("eventId", linha.getId().toString());
        envelope.put("eventType", linha.getTipoEvento());
        envelope.put("eventVersion", linha.getVersaoEvento());
        envelope.put("occurredAt", linha.getOcorridoEm().toString());
        envelope.set("payload", jsonMapper.readTree(linha.getPayload()));
        return jsonMapper.writeValueAsString(envelope);
    }

    /**
     * Erro e causa raiz, porque o KafkaTemplate embrulha a exceção do produtor numa KafkaException genérica.
     */
    private static String descrever(Throwable erro) {
        Throwable raiz = erro;
        while (raiz.getCause() != null && raiz.getCause() != raiz) {
            raiz = raiz.getCause();
        }
        String descricao = erro.getClass().getName() + ": " + erro.getMessage();
        return raiz == erro ? descricao : descricao + "; causa: " + raiz.getClass().getName() + ": " + raiz.getMessage();
    }

    private void registrarFalha(OutboxEntity linha, Throwable erro) {
        Instant agora = clock.instant();
        var relay = properties.relay();
        Instant proxima = agora.plus(relay.backoff().aposFalhas(linha.getTentativas() + 1));
        String descricao = descrever(erro);
        boolean definitiva = linha.registrarFalha(descricao, agora, proxima, relay.limiteDeTentativas());
        if (definitiva) {
            log.error("Evento {} do tipo {} para a chave {} marcado como falha definitiva após {} tentativas: {}",
                    linha.getId(), linha.getTipoEvento(), linha.getChaveParticao(), linha.getTentativas(), descricao);
        } else {
            log.warn("Falha ao publicar o evento {} na tentativa {}; nova tentativa a partir de {}: {}",
                    linha.getId(), linha.getTentativas(), proxima, descricao);
        }
    }
}
