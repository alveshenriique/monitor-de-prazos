package com.monitordeprazos.notificacao.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PrazoMonitoradoTest {

    private static final UUID PRAZO_ID = UUID.fromString("0f0e2b0c-3a51-4f5e-9d1e-1a2b3c4d5e6f");
    private static final String PROCESSO = "0000001-02.2026.8.26.0100";

    @Test
    void guardaUmaCopiaImutavelDosDiasDesconsiderados() {
        List<DiaDesconsiderado> dias = new ArrayList<>();
        dias.add(new DiaDesconsiderado(LocalDate.of(2026, 3, 14), "FIM_DE_SEMANA", "Sábado"));

        PrazoMonitorado prazo = new PrazoMonitorado(PRAZO_ID, PROCESSO, LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 31), 15, dias);
        dias.clear();

        assertThat(prazo.diasDesconsiderados()).hasSize(1);
        assertThatThrownBy(() -> prazo.diasDesconsiderados().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest(name = "publicação {0}, início {1}, vencimento {2}")
    @CsvSource({
            "2026-03-10, 2026-03-09, 2026-03-31",
            "2026-03-10, 2026-03-11, 2026-03-10"
    })
    void recusaDatasForaDeOrdem(LocalDate publicacao, LocalDate inicio, LocalDate vencimento) {
        assertThatThrownBy(() -> new PrazoMonitorado(PRAZO_ID, PROCESSO, publicacao, inicio, vencimento, 15, List.of()))
                .isInstanceOf(PrazoMonitoradoInvalidoException.class);
    }

    @Test
    void recusaPrazoSemDiasUteis() {
        assertThatThrownBy(() -> new PrazoMonitorado(PRAZO_ID, PROCESSO, LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 11), 0, List.of()))
                .isInstanceOf(PrazoMonitoradoInvalidoException.class)
                .hasMessageContaining("pelo menos um dia útil");
    }

    @Test
    void recusaCamposObrigatoriosAusentes() {
        assertThatThrownBy(() -> new PrazoMonitorado(null, PROCESSO, LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 31), 15, List.of()))
                .isInstanceOf(PrazoMonitoradoInvalidoException.class);
        assertThatThrownBy(() -> new PrazoMonitorado(PRAZO_ID, " ", LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 31), 15, List.of()))
                .isInstanceOf(PrazoMonitoradoInvalidoException.class);
        assertThatThrownBy(() -> new PrazoMonitorado(PRAZO_ID, "00000010220268260100", LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 31), 15, List.of()))
                .isInstanceOf(PrazoMonitoradoInvalidoException.class)
                .hasMessageContaining("formato CNJ");
        assertThatThrownBy(() -> new DiaDesconsiderado(LocalDate.of(2026, 3, 14), "", "Sábado"))
                .isInstanceOf(PrazoMonitoradoInvalidoException.class);
    }
}
