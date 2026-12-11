package com.monitordeprazos.notificacao.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Arrays;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class UrgenciaTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 10);

    @ParameterizedTest(name = "vencimento em {0}: {1}")
    @CsvSource({
            "2026-01-01, VENCIDO",
            "2026-12-09, VENCIDO",
            "2026-12-10, VENCE_HOJE",
            "2026-12-11, CRITICO",
            "2026-12-12, CRITICO",
            "2026-12-13, ATENCAO",
            "2026-12-15, ATENCAO",
            "2026-12-16, NORMAL",
            "2027-06-30, NORMAL"
    })
    void classificaPorDiasCorridosAteOVencimento(LocalDate vencimento, Urgencia esperada) {
        assertThat(Urgencia.de(vencimento, HOJE)).isEqualTo(esperada);
    }

    @ParameterizedTest(name = "dia 31 de dezembro com vencimento em {0}: {1}")
    @CsvSource({
            "2027-01-01, CRITICO",
            "2027-01-02, CRITICO",
            "2027-01-05, ATENCAO",
            "2027-01-06, NORMAL"
    })
    void contaDiasCorridosNaViradaDoAno(LocalDate vencimento, Urgencia esperada) {
        assertThat(Urgencia.de(vencimento, LocalDate.of(2026, 12, 31))).isEqualTo(esperada);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Urgencia.class)
    void faixaContemExatamenteOsVencimentosDaquelaUrgencia(Urgencia urgencia) {
        FaixaDeVencimento faixa = urgencia.faixa(HOJE);

        for (int dias = -30; dias <= 30; dias++) {
            LocalDate vencimento = HOJE.plusDays(dias);
            assertThat(faixa.contem(vencimento))
                    .as("vencimento %s na faixa de %s", vencimento, urgencia)
                    .isEqualTo(Urgencia.de(vencimento, HOJE) == urgencia);
        }
    }

    @ParameterizedTest(name = "{0} dias")
    @ValueSource(ints = {-400, -1, 0, 1, 2, 3, 5, 6, 400})
    void cadaVencimentoCaiEmUmaUnicaFaixa(int dias) {
        LocalDate vencimento = HOJE.plusDays(dias);

        long faixas = Arrays.stream(Urgencia.values()).filter(u -> u.faixa(HOJE).contem(vencimento)).count();

        assertThat(faixas).isEqualTo(1);
    }
}
