package com.monitordeprazos.notificacao.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.monitordeprazos.notificacao.application.port.in.PrazoCalculadoRecebido;
import com.monitordeprazos.notificacao.application.port.in.ResultadoDoRecebimento;
import com.monitordeprazos.notificacao.domain.model.DiaDesconsiderado;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import com.monitordeprazos.notificacao.domain.model.Urgencia;
import com.monitordeprazos.notificacao.domain.service.CalculadoraDeUrgencia;
import com.monitordeprazos.notificacao.fake.NotificadorEmMemoria;
import com.monitordeprazos.notificacao.fake.PrazoMonitoradoRepositoryEmMemoria;
import com.monitordeprazos.notificacao.fake.RegistroDeEventosProcessadosEmMemoria;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RegistrarPrazoCalculadoServiceTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-10T15:00:00Z"), SAO_PAULO);

    private final RegistroDeEventosProcessadosEmMemoria eventos = new RegistroDeEventosProcessadosEmMemoria();
    private final PrazoMonitoradoRepositoryEmMemoria repository = new PrazoMonitoradoRepositoryEmMemoria();
    private final NotificadorEmMemoria notificador = new NotificadorEmMemoria();
    private final RegistrarPrazoCalculadoService service = new RegistrarPrazoCalculadoService(
            eventos, repository, notificador, new CalculadoraDeUrgencia(RELOGIO), RELOGIO);

    @Test
    void monitoraOPrazoENotificaComAUrgenciaDeHoje() {
        var evento = evento(UUID.randomUUID(), prazoComVencimento(LocalDate.of(2026, 12, 12)));

        var resultado = service.registrar(evento);

        assertThat(resultado).isInstanceOfSatisfying(ResultadoDoRecebimento.Registrado.class, registrado -> {
            assertThat(registrado.prazo().urgencia()).isEqualTo(Urgencia.CRITICO);
            assertThat(registrado.prazo().diasCorridosAteVencimento()).isEqualTo(2);
        });
        assertThat(repository.todos()).containsExactly(evento.prazo());
        assertThat(repository.eventoDe(evento.prazo().prazoId())).isEqualTo(evento.eventId());
        assertThat(eventos.todos()).containsExactly(evento.eventId());
        assertThat(notificador.enviadas()).singleElement().satisfies(notificacao -> {
            assertThat(notificacao.eventId()).isEqualTo(evento.eventId());
            assertThat(notificacao.prazo().prazo()).isEqualTo(evento.prazo());
            assertThat(notificacao.prazo().urgencia()).isEqualTo(Urgencia.CRITICO);
        });
    }

    @Test
    void descartaEventIdRepetidoSemErroESemNovaNotificacao() {
        var evento = evento(UUID.randomUUID(), prazoComVencimento(LocalDate.of(2026, 12, 30)));
        service.registrar(evento);

        var resultado = service.registrar(evento);

        assertThat(resultado).isEqualTo(new ResultadoDoRecebimento.EventoRepetido(evento.eventId()));
        assertThat(repository.todos()).hasSize(1);
        assertThat(notificador.enviadas()).hasSize(1);
    }

    @Test
    void outroEventoDoMesmoPrazoNaoSobrescreveNemNotificaDeNovo() {
        var prazo = prazoComVencimento(LocalDate.of(2026, 12, 30));
        var primeiro = evento(UUID.randomUUID(), prazo);
        var segundo = evento(UUID.randomUUID(), prazo);
        service.registrar(primeiro);

        var resultado = service.registrar(segundo);

        assertThat(resultado)
                .isEqualTo(new ResultadoDoRecebimento.PrazoJaMonitorado(segundo.eventId(), prazo.prazoId()));
        assertThat(repository.eventoDe(prazo.prazoId())).isEqualTo(primeiro.eventId());
        assertThat(eventos.todos()).containsExactlyInAnyOrder(primeiro.eventId(), segundo.eventId());
        assertThat(notificador.enviadas()).hasSize(1);
    }

    private static PrazoCalculadoRecebido evento(UUID eventId, PrazoMonitorado prazo) {
        return new PrazoCalculadoRecebido(eventId, Instant.parse("2026-12-10T14:59:00Z"), prazo);
    }

    static PrazoMonitorado prazoComVencimento(LocalDate vencimento) {
        return new PrazoMonitorado(UUID.randomUUID(), "0000001-02.2026.8.26.0100", vencimento.minusDays(20),
                vencimento.minusDays(19), vencimento, 13,
                List.of(new DiaDesconsiderado(vencimento.minusDays(3), "FIM_DE_SEMANA", "Sábado")));
    }
}
