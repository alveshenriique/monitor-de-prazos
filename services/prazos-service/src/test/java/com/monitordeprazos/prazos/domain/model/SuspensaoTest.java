package com.monitordeprazos.prazos.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class SuspensaoTest {

    private static final LocalDate INICIO = LocalDate.of(2026, 10, 23);
    private static final LocalDate FIM = LocalDate.of(2026, 10, 27);

    @ParameterizedTest(name = "CPC, art. 216: {0} dentro da suspensão = {1}")
    @CsvSource({
            "2026-10-22, false",
            "2026-10-23, true",
            "2026-10-25, true",
            "2026-10-27, true",
            "2026-10-28, false"
    })
    void contemAsDatasInicialEFinal(LocalDate data, boolean esperado) {
        assertThat(new Suspensao(INICIO, FIM, TipoSuspensao.SUSPENSAO_DE_PRAZO, "Portaria do tribunal").contem(data)).isEqualTo(esperado);
    }

    @Test
    void suspensaoDeUmDia() {
        var suspensao = Suspensao.doDia(INICIO, TipoSuspensao.SUSPENSAO_DE_PRAZO, "Feriado municipal");

        assertThat(suspensao.inicio()).isEqualTo(suspensao.fim());
        assertThat(suspensao.contem(INICIO)).isTrue();
    }

    @Test
    void rejeitaFimAntesDoInicio() {
        assertThatThrownBy(() -> new Suspensao(FIM, INICIO, TipoSuspensao.EXPEDIENTE_ALTERADO, "Indisponibilidade"))
                .isInstanceOf(SuspensaoInvalidaException.class);
    }

    @Test
    void exigeDatas() {
        assertThatThrownBy(() -> new Suspensao(null, FIM, TipoSuspensao.EXPEDIENTE_ALTERADO, "Indisponibilidade"))
                .isInstanceOf(SuspensaoInvalidaException.class);
        assertThatThrownBy(() -> new Suspensao(INICIO, null, TipoSuspensao.EXPEDIENTE_ALTERADO, "Indisponibilidade"))
                .isInstanceOf(SuspensaoInvalidaException.class);
    }

    @Test
    void exigeTipo() {
        assertThatThrownBy(() -> new Suspensao(INICIO, FIM, null, "Portaria do tribunal"))
                .isInstanceOf(SuspensaoInvalidaException.class)
                .hasMessageContaining("tipo");
    }

    @ParameterizedTest(name = "CPC, art. 224, § 1º: tipo {0} gera o motivo {1}")
    @CsvSource({
            "SUSPENSAO_DE_PRAZO, SUSPENSAO_DE_PRAZO",
            "EXPEDIENTE_ALTERADO, EXPEDIENTE_ALTERADO"
    })
    void cadaTipoTemSeuMotivo(TipoSuspensao tipo, MotivoDesconsideracao motivo) {
        assertThat(tipo.motivo()).isEqualTo(motivo);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void exigeMotivo(String motivo) {
        assertThatThrownBy(() -> new Suspensao(INICIO, FIM, TipoSuspensao.SUSPENSAO_DE_PRAZO, motivo))
                .isInstanceOf(SuspensaoInvalidaException.class);
    }
}
