package com.monitordeprazos.prazos.adapter.in.kafka;

import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoUseCase;
import com.monitordeprazos.prazos.application.port.in.ResultadoDoRegistro;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consome PublicacaoRecebida e registra a publicação. O consumo é idempotente pelo eventId.
 * Erros seguem o {@code DefaultErrorHandler} de {@link ConsumidorKafkaConfig}.
 */
@Component
class PublicacaoRecebidaListener {

    private static final Logger log = LoggerFactory.getLogger(PublicacaoRecebidaListener.class);

    private final PublicacaoRecebidaParser parser;
    private final RegistrarPublicacaoUseCase registrarPublicacao;

    PublicacaoRecebidaListener(PublicacaoRecebidaParser parser, RegistrarPublicacaoUseCase registrarPublicacao) {
        this.parser = parser;
        this.registrarPublicacao = registrarPublicacao;
    }

    @KafkaListener(id = "publicacoes-recebidas", idIsGroup = false, topics = "${prazos.kafka.topico-publicacoes}")
    void consumir(ConsumerRecord<String, String> registro) {
        var comando = parser.ler(registro.value());
        switch (registrarPublicacao.registrar(comando)) {
            case ResultadoDoRegistro.Novo(var prazo) -> log.info(
                    "Prazo {} calculado para o processo {} a partir do evento {}, vencimento em {}",
                    prazo.id(), comando.numeroProcesso(), comando.chaveIdempotencia(), prazo.prazo().vencimento());
            case ResultadoDoRegistro.Repetido(var prazo) -> log.info(
                    "Evento {} já processado; prazo {} mantido sem recálculo",
                    comando.chaveIdempotencia(), prazo.id());
            case ResultadoDoRegistro.ChaveReutilizada(var original) ->
                    throw new EventIdReutilizadoException(comando.chaveIdempotencia(), original.id());
        }
    }
}
