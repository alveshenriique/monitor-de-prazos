package com.monitordeprazos.notificacao;

import static org.assertj.core.api.Assertions.fail;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.springframework.kafka.core.ConsumerFactory;

/**
 * Lê um tópico inteiro, do início ao último offset existente no momento da leitura.
 * Os registros de cada partição vêm em ordem de offset.
 */
public final class LeitorDeTopico {

    private static final Duration LIMITE = Duration.ofSeconds(30);

    private LeitorDeTopico() {
    }

    public static List<ConsumerRecord<String, String>> lerTudo(
            ConsumerFactory<String, String> consumerFactory, String topico) {
        try (Consumer<String, String> consumidor =
                consumerFactory.createConsumer("leitor-" + UUID.randomUUID(), "leitor-de-topico")) {
            List<TopicPartition> particoes = consumidor.partitionsFor(topico).stream()
                    .map(info -> new TopicPartition(topico, info.partition()))
                    .toList();
            consumidor.assign(particoes);
            consumidor.seekToBeginning(particoes);
            Map<TopicPartition, Long> fim = consumidor.endOffsets(particoes);
            List<ConsumerRecord<String, String>> lidos = new ArrayList<>();
            Instant prazo = Instant.now().plus(LIMITE);
            while (particoes.stream().anyMatch(p -> consumidor.position(p) < fim.get(p))) {
                if (Instant.now().isAfter(prazo)) {
                    fail("O tópico %s não foi lido até o fim em %s", topico, LIMITE);
                }
                consumidor.poll(Duration.ofMillis(200)).forEach(lidos::add);
            }
            return lidos;
        }
    }
}
