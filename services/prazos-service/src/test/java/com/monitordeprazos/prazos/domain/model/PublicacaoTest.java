package com.monitordeprazos.prazos.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PublicacaoTest {

    private static final NumeroProcesso PROCESSO = new NumeroProcesso("0001234-03.2026.8.26.0100");
    private static final LocalDate DATA = LocalDate.of(2026, 3, 6);

    @ParameterizedTest(name = "CPC, art. 219: prazo de {0} dias úteis é aceito")
    @ValueSource(ints = {1, 5, 15, 30})
    void aceitaPrazoPositivo(int prazo) {
        assertThat(new Publicacao(PROCESSO, DATA, prazo).prazoEmDias()).isEqualTo(prazo);
    }

    @ParameterizedTest(name = "CPC, art. 219: prazo de {0} dias é rejeitado")
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void rejeitaPrazoMenorOuIgualAZero(int prazo) {
        assertThatThrownBy(() -> new Publicacao(PROCESSO, DATA, prazo))
                .isInstanceOf(PublicacaoInvalidaException.class)
                .hasMessageContaining("maior que zero");
    }

    @Test
    void exigeNumeroDoProcesso() {
        assertThatThrownBy(() -> new Publicacao(null, DATA, 5))
                .isInstanceOf(PublicacaoInvalidaException.class);
    }

    @Test
    void exigeDataDeDisponibilizacao() {
        assertThatThrownBy(() -> new Publicacao(PROCESSO, null, 5))
                .isInstanceOf(PublicacaoInvalidaException.class);
    }
}
