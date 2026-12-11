package com.monitordeprazos.prazos.adapter.in.kafka;

import com.monitordeprazos.prazos.domain.model.DominioException;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

/**
 * Tratamento de erro dos consumidores.
 *
 * <ul>
 *   <li>Mensagem malformada, com violação de regra de negócio ou com eventId já usado para outro conteúdo
 *       vai direto para {@code <tópico>.dlt}.
 *   <li>Qualquer outra falha é tratada como transitória: novas tentativas com backoff exponencial
 *       e, esgotadas as tentativas, envio para {@code <tópico>.dlt}.
 * </ul>
 *
 * <p>O offset só é confirmado depois do processamento ou do envio para a DLT.
 * Na DLT a partição é escolhida pela chave, que é o número do processo.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ConsumidorKafkaProperties.class)
class ConsumidorKafkaConfig {

    static final String SUFIXO_DLT = ".dlt";

    @Bean
    DefaultErrorHandler errorHandler(KafkaOperations<Object, Object> kafka, ConsumidorKafkaProperties properties) {
        var recoverer = new DeadLetterPublishingRecoverer(kafka,
                (registro, erro) -> new TopicPartition(registro.topic() + SUFIXO_DLT, -1));
        var retry = properties.retry();
        var backOff = new ExponentialBackOffWithMaxRetries(retry.tentativas());
        backOff.setInitialInterval(retry.intervaloInicial().toMillis());
        backOff.setMultiplier(retry.multiplicador());
        backOff.setMaxInterval(retry.intervaloMaximo().toMillis());
        var handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(
                MensagemInvalidaException.class, EventIdReutilizadoException.class, DominioException.class);
        return handler;
    }
}
