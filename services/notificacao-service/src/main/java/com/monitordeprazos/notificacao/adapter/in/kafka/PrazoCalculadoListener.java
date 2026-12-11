package com.monitordeprazos.notificacao.adapter.in.kafka;

import com.monitordeprazos.notificacao.application.port.in.RegistrarPrazoCalculadoUseCase;
import com.monitordeprazos.notificacao.application.port.in.ResultadoDoRecebimento;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consome PrazoCalculado e passa a monitorar o prazo. O consumo é idempotente pelo eventId do envelope.
 * Erros seguem o {@code DefaultErrorHandler} de {@link ConsumidorKafkaConfig}.
 */
@Component
class PrazoCalculadoListener {

    private static final Logger log = LoggerFactory.getLogger(PrazoCalculadoListener.class);

    private final PrazoCalculadoParser parser;
    private final RegistrarPrazoCalculadoUseCase registrarPrazoCalculado;

    PrazoCalculadoListener(PrazoCalculadoParser parser, RegistrarPrazoCalculadoUseCase registrarPrazoCalculado) {
        this.parser = parser;
        this.registrarPrazoCalculado = registrarPrazoCalculado;
    }

    @KafkaListener(id = "prazos-calculados", idIsGroup = false,
            topics = "${notificacao.kafka.topico-prazos-calculados}")
    void consumir(ConsumerRecord<String, String> registro) {
        var evento = parser.ler(registro.value());
        switch (registrarPrazoCalculado.registrar(evento)) {
            case ResultadoDoRecebimento.Registrado(var prazo) -> log.info(
                    "Prazo {} do processo {} monitorado a partir do evento {}, vencimento em {}, urgência {}",
                    prazo.prazo().prazoId(), prazo.prazo().numeroProcesso(), evento.eventId(),
                    prazo.prazo().vencimento(), prazo.urgencia());
            case ResultadoDoRecebimento.EventoRepetido(var eventId) ->
                    log.info("Evento {} já processado; descartado sem efeito", eventId);
            case ResultadoDoRecebimento.PrazoJaMonitorado(var eventId, var prazoId) -> log.warn(
                    "Evento {} traz o prazo {}, já monitorado por outro evento; prazo mantido", eventId, prazoId);
        }
    }
}
