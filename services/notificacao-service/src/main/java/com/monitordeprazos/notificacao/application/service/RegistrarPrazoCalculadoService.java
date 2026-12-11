package com.monitordeprazos.notificacao.application.service;

import com.monitordeprazos.notificacao.application.port.PrazoComUrgencia;
import com.monitordeprazos.notificacao.application.port.in.PrazoCalculadoRecebido;
import com.monitordeprazos.notificacao.application.port.in.RegistrarPrazoCalculadoUseCase;
import com.monitordeprazos.notificacao.application.port.in.ResultadoDoRecebimento;
import com.monitordeprazos.notificacao.application.port.out.NotificadorEmTempoReal;
import com.monitordeprazos.notificacao.application.port.out.NovoPrazoMonitorado;
import com.monitordeprazos.notificacao.application.port.out.PrazoMonitoradoRepository;
import com.monitordeprazos.notificacao.application.port.out.RegistroDeEventosProcessados;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import com.monitordeprazos.notificacao.domain.service.CalculadoraDeUrgencia;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

/**
 * Passa a monitorar o prazo de um PrazoCalculado.
 *
 * <p>O registro do eventId e a gravação do prazo acontecem na mesma transação. Uma entrega repetida do
 * mesmo evento, seja pela publicação pelo menos uma vez do prazos-service, seja por um reprocessamento
 * depois de falha no consumidor, encontra o eventId já registrado e é descartada.
 */
public class RegistrarPrazoCalculadoService implements RegistrarPrazoCalculadoUseCase {

    static final String TIPO_EVENTO = "PrazoCalculado";

    private final RegistroDeEventosProcessados registroDeEventos;
    private final PrazoMonitoradoRepository repository;
    private final NotificadorEmTempoReal notificador;
    private final CalculadoraDeUrgencia calculadoraDeUrgencia;
    private final Clock clock;

    public RegistrarPrazoCalculadoService(
            RegistroDeEventosProcessados registroDeEventos,
            PrazoMonitoradoRepository repository,
            NotificadorEmTempoReal notificador,
            CalculadoraDeUrgencia calculadoraDeUrgencia,
            Clock clock) {
        this.registroDeEventos = Objects.requireNonNull(registroDeEventos, "registroDeEventos");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notificador = Objects.requireNonNull(notificador, "notificador");
        this.calculadoraDeUrgencia = Objects.requireNonNull(calculadoraDeUrgencia, "calculadoraDeUrgencia");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    @Transactional
    public ResultadoDoRecebimento registrar(PrazoCalculadoRecebido evento) {
        Instant agora = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
        if (!registroDeEventos.registrar(evento.eventId(), TIPO_EVENTO, evento.ocorridoEm(), agora)) {
            return new ResultadoDoRecebimento.EventoRepetido(evento.eventId());
        }

        PrazoMonitorado prazo = evento.prazo();
        if (repository.existe(prazo.prazoId())) {
            return new ResultadoDoRecebimento.PrazoJaMonitorado(evento.eventId(), prazo.prazoId());
        }

        repository.salvar(prazo, evento.eventId(), agora);
        var comUrgencia = PrazoComUrgencia.em(calculadoraDeUrgencia.hoje(), prazo);
        notificador.notificar(new NovoPrazoMonitorado(evento.eventId(), comUrgencia));
        return new ResultadoDoRecebimento.Registrado(comUrgencia);
    }
}
