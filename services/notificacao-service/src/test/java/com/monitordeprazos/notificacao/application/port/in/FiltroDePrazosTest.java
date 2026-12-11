package com.monitordeprazos.notificacao.application.port.in;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class FiltroDePrazosTest {

    @ParameterizedTest(name = "\"{0}\" vira {1}")
    @CsvSource({
            "0001234-03.2026, 0001234032026",
            "' 0001234 ', 0001234",
            "8.26.0100, 8260100"
    })
    void guardaSoOsDigitosDoTrecho(String trecho, String digitos) {
        assertThat(new FiltroDePrazos(Optional.empty(), Optional.of(trecho)).digitosDoProcesso()).hasValue(digitos);
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"", " ", "-.", " - "})
    void trechoSemDigitosNaoFiltra(String trecho) {
        assertThat(new FiltroDePrazos(Optional.empty(), Optional.of(trecho)).digitosDoProcesso()).isEmpty();
    }

    @Test
    void recusaTrechoComLetras() {
        assertThatThrownBy(() -> new FiltroDePrazos(Optional.empty(), Optional.of("12a4")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
