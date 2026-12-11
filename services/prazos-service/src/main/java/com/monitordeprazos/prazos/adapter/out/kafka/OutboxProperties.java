package com.monitordeprazos.prazos.adapter.out.kafka;

import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração da outbox em {@code prazos.outbox}.
 *
 * @param topicos tópico de destino de cada tipo de evento
 */
@ConfigurationProperties("prazos.outbox")
record OutboxProperties(Map<String, String> topicos, Relay relay, Limpeza limpeza, Saude saude) {

    /**
     * @param intervalo pausa entre o fim de um ciclo do relay e o início do seguinte
     * @param lote número máximo de linhas travadas e publicadas por transação
     * @param esperaConfirmacao tempo máximo de espera pela confirmação do broker, maior que o
     *     {@code delivery.timeout.ms} do produtor
     * @param limiteDeTentativas tentativas até a linha ser marcada como falha definitiva
     */
    record Relay(Duration intervalo, int lote, Duration esperaConfirmacao, int limiteDeTentativas, Backoff backoff) {
    }

    /**
     * Espera antes da próxima tentativa: {@code inicial} multiplicado por {@code multiplicador} a cada falha,
     * limitado a {@code maximo}.
     */
    record Backoff(Duration inicial, double multiplicador, Duration maximo) {

        Duration aposFalhas(int falhas) {
            double espera = inicial.toMillis() * Math.pow(multiplicador, Math.max(0, falhas - 1));
            return espera >= maximo.toMillis() ? maximo : Duration.ofMillis((long) espera);
        }
    }

    /**
     * @param reterPor idade a partir da qual uma linha publicada é apagada
     */
    record Limpeza(Duration intervalo, Duration reterPor) {
    }

    /**
     * @param idadeMaxima idade da linha pendente mais antiga a partir da qual o health indicator fica DOWN
     */
    record Saude(Duration idadeMaxima) {
    }
}
