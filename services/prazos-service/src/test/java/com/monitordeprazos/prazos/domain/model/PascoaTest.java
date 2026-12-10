package com.monitordeprazos.prazos.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PascoaTest {

    @ParameterizedTest(name = "Base dos feriados móveis, CPC, art. 216: Páscoa de {0} em {1}")
    @CsvSource({
            "2008, 2008-03-23",
            "2019, 2019-04-21",
            "2024, 2024-03-31",
            "2025, 2025-04-20",
            "2026, 2026-04-05",
            "2027, 2027-03-28",
            "2028, 2028-04-16",
            "2038, 2038-04-25"
    })
    void calculaDatasConhecidas(int ano, LocalDate esperada) {
        assertThat(Pascoa.domingoDePascoa(ano)).isEqualTo(esperada);
    }

    @Test
    void pascoaSempreCaiNumDomingoEntre22DeMarcoE25DeAbril() {
        for (int ano = 1900; ano <= 2100; ano++) {
            LocalDate pascoa = Pascoa.domingoDePascoa(ano);

            assertThat(pascoa.getDayOfWeek()).as("dia da semana em %d", ano).isEqualTo(DayOfWeek.SUNDAY);
            assertThat(pascoa).as("intervalo em %d", ano)
                    .isBetween(LocalDate.of(ano, 3, 22), LocalDate.of(ano, 4, 25));
        }
    }

    @Test
    void rejeitaAnoAnteriorAoCalendarioGregoriano() {
        assertThatThrownBy(() -> Pascoa.domingoDePascoa(1582)).isInstanceOf(IllegalArgumentException.class);
    }
}
