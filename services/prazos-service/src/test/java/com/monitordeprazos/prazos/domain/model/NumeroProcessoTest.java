package com.monitordeprazos.prazos.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Números válidos calculados à parte, fora do código, pelo algoritmo do anexo da Resolução CNJ 65/2008.
 */
class NumeroProcessoTest {

    @ParameterizedTest(name = "Resolução CNJ 65/2008, art. 1º e anexo: {0} é válido")
    @ValueSource(strings = {
            "0001234-03.2026.8.26.0100",
            "1002345-63.2025.5.02.0001",
            "0800012-61.2027.4.03.8100",
            "5000001-48.2024.8.13.0024",
            "0000001-85.2026.1.00.0000"
    })
    void aceitaNumeroComDigitoVerificadorCorreto(String valor) {
        assertThat(new NumeroProcesso(valor).valor()).isEqualTo(valor);
    }

    @ParameterizedTest(name = "Resolução CNJ 65/2008, anexo: dígito errado em {0}")
    @ValueSource(strings = {
            "0001234-04.2026.8.26.0100",
            "0001234-30.2026.8.26.0100",
            "1002345-63.2025.5.02.0002",
            "0800012-61.2026.4.03.8100",
            "5000001-48.2024.8.13.0042"
    })
    void rejeitaDigitoVerificadorErrado(String valor) {
        assertThatThrownBy(() -> new NumeroProcesso(valor))
                .isInstanceOf(NumeroProcessoInvalidoException.class)
                .hasMessageContaining("dígito verificador");
    }

    @ParameterizedTest(name = "Resolução CNJ 65/2008, art. 1º: formato inválido em ''{0}''")
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "00012340320268260100",
            "0001234-03.2026.8.26.010",
            "001234-03.2026.8.26.0100",
            "0001234-03-2026.8.26.0100",
            "0001234-03.2026.08.26.0100",
            "A001234-03.2026.8.26.0100",
            " 0001234-03.2026.8.26.0100",
            "0001234-03.2026.8.26.0100 "
    })
    void rejeitaFormatoForaDoPadrao(String valor) {
        assertThatThrownBy(() -> new NumeroProcesso(valor))
                .isInstanceOf(NumeroProcessoInvalidoException.class);
    }

    @ParameterizedTest(name = "Resolução CNJ 65/2008, anexo: DV de {0}.{1}.{2}.{3}.{4} é {5}")
    @CsvSource({
            "0001234, 2026, 8, 26, 0100, 03",
            "1002345, 2025, 5, 02, 0001, 63",
            "0800012, 2027, 4, 03, 8100, 61",
            "5000001, 2024, 8, 13, 0024, 48",
            "0000001, 2026, 1, 00, 0000, 85"
    })
    void calculaDigitoVerificador(String sequencial, String ano, String segmento, String tribunal,
            String origem, String esperado) {
        assertThat(NumeroProcesso.calcularDigitoVerificador(sequencial, ano, segmento, tribunal, origem))
                .isEqualTo(esperado);
    }

    @Test
    void numerosIguaisSaoIguais() {
        assertThat(new NumeroProcesso("0001234-03.2026.8.26.0100"))
                .isEqualTo(new NumeroProcesso("0001234-03.2026.8.26.0100"))
                .hasToString("0001234-03.2026.8.26.0100");
    }
}
