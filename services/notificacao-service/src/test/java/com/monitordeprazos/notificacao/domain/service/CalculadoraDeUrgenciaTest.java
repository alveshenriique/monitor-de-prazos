package com.monitordeprazos.notificacao.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.monitordeprazos.notificacao.domain.model.Urgencia;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CalculadoraDeUrgenciaTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    @Test
    void usaODiaDoFusoDoRelogio() {
        // 10/12/2026 às 23h30 em São Paulo já é 11/12 em UTC.
        Clock relogio = Clock.fixed(Instant.parse("2026-12-11T02:30:00Z"), SAO_PAULO);
        CalculadoraDeUrgencia calculadora = new CalculadoraDeUrgencia(relogio);

        assertThat(calculadora.hoje()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(calculadora.urgenciaDe(LocalDate.of(2026, 12, 10))).isEqualTo(Urgencia.VENCE_HOJE);
    }

    @Test
    void mesmoVencimentoMudaDeUrgenciaComOPassarDosDias() {
        LocalDate vencimento = LocalDate.of(2026, 12, 15);

        assertThat(new CalculadoraDeUrgencia(relogioEm("2026-12-09")).urgenciaDe(vencimento)).isEqualTo(Urgencia.NORMAL);
        assertThat(new CalculadoraDeUrgencia(relogioEm("2026-12-10")).urgenciaDe(vencimento)).isEqualTo(Urgencia.ATENCAO);
        assertThat(new CalculadoraDeUrgencia(relogioEm("2026-12-13")).urgenciaDe(vencimento)).isEqualTo(Urgencia.CRITICO);
        assertThat(new CalculadoraDeUrgencia(relogioEm("2026-12-15")).urgenciaDe(vencimento)).isEqualTo(Urgencia.VENCE_HOJE);
        assertThat(new CalculadoraDeUrgencia(relogioEm("2026-12-16")).urgenciaDe(vencimento)).isEqualTo(Urgencia.VENCIDO);
    }

    @Test
    void faixaDeUrgenciaSegueOHojeDoRelogio() {
        CalculadoraDeUrgencia calculadora = new CalculadoraDeUrgencia(relogioEm("2026-12-10"));

        var faixa = calculadora.faixaDe(Urgencia.CRITICO);

        assertThat(faixa.desde()).isEqualTo(Optional.of(LocalDate.of(2026, 12, 11)));
        assertThat(faixa.ate()).isEqualTo(Optional.of(LocalDate.of(2026, 12, 12)));
    }

    private static Clock relogioEm(String dia) {
        return Clock.fixed(LocalDate.parse(dia).atTime(12, 0).atZone(SAO_PAULO).toInstant(), SAO_PAULO);
    }
}
