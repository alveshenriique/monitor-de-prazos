package com.monitordeprazos.prazos.adapter.in.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.monitordeprazos.prazos.application.port.in.Canal;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoCommand;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

class PublicacaoRecebidaParserTest {

    private static final String EVENT_ID = "6f1c2a7e-3b9d-4f0a-9c1e-2d8b7a5e4f10";

    private final PublicacaoRecebidaParser parser = new PublicacaoRecebidaParser(JsonMapper.builder().build());

    @Test
    void leOEnvelopeEUsaOEventIdComoChaveDeIdempotencia() {
        RegistrarPublicacaoCommand comando = parser.ler("""
                {"eventId": "%s", "eventType": "PublicacaoRecebida", "eventVersion": 1,
                 "occurredAt": "2026-03-09T10:00:00Z",
                 "payload": {"numeroProcesso": "0001234-03.2026.8.26.0100",
                             "dataDisponibilizacao": "2026-03-09", "prazoEmDias": 15}}
                """.formatted(EVENT_ID));

        assertThat(comando).isEqualTo(new RegistrarPublicacaoCommand(
                Canal.KAFKA, EVENT_ID, "0001234-03.2026.8.26.0100", LocalDate.of(2026, 3, 9), 15));
    }

    @Test
    void naoValidaRegraDeNegocio() {
        RegistrarPublicacaoCommand comando = parser.ler(envelope("PublicacaoRecebida", 1,
                "{\"numeroProcesso\": \"0001234-99.2026.8.26.0100\", \"dataDisponibilizacao\": \"2026-03-09\","
                        + " \"prazoEmDias\": 0}"));

        assertThat(comando.prazoEmDias()).as("o domínio valida o prazo e o número").isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "{nao é json",
            "[1, 2]",
            "\"texto\"",
            "{\"eventType\": \"PublicacaoRecebida\", \"eventVersion\": 1, \"payload\": {}}",
            "{\"eventId\": \"nao-uuid\", \"eventType\": \"PublicacaoRecebida\", \"eventVersion\": 1, \"payload\": {}}",
            "{\"eventId\": \"6f1c2a7e-3b9d-4f0a-9c1e-2d8b7a5e4f10\", \"eventType\": \"PublicacaoRecebida\", \"eventVersion\": 1}"
    })
    void envelopeInvalidoEMensagemInvalida(String mensagem) {
        assertThatThrownBy(() -> parser.ler(mensagem)).isInstanceOf(MensagemInvalidaException.class);
    }

    @Test
    void tipoDeEventoDiferenteEMensagemInvalida() {
        assertThatThrownBy(() -> parser.ler(envelope("PrazoCalculado", 1, payloadValido())))
                .isInstanceOf(MensagemInvalidaException.class)
                .hasMessageContaining("PrazoCalculado");
    }

    @Test
    void versaoNaoSuportadaEMensagemInvalida() {
        assertThatThrownBy(() -> parser.ler(envelope("PublicacaoRecebida", 2, payloadValido())))
                .isInstanceOf(MensagemInvalidaException.class)
                .hasMessageContaining("eventVersion 2");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"dataDisponibilizacao\": \"2026-03-09\", \"prazoEmDias\": 15}",
            "{\"numeroProcesso\": 123, \"dataDisponibilizacao\": \"2026-03-09\", \"prazoEmDias\": 15}",
            "{\"numeroProcesso\": \"0001234-03.2026.8.26.0100\", \"dataDisponibilizacao\": \"09/03/2026\", \"prazoEmDias\": 15}",
            "{\"numeroProcesso\": \"0001234-03.2026.8.26.0100\", \"dataDisponibilizacao\": \"2026-03-09\", \"prazoEmDias\": \"15\"}",
            "{\"numeroProcesso\": \"0001234-03.2026.8.26.0100\", \"dataDisponibilizacao\": \"2026-03-09\", \"prazoEmDias\": 1.5}",
            "{\"numeroProcesso\": \"0001234-03.2026.8.26.0100\", \"dataDisponibilizacao\": \"2026-03-09\"}"
    })
    void payloadForaDoContratoEMensagemInvalida(String payload) {
        assertThatThrownBy(() -> parser.ler(envelope("PublicacaoRecebida", 1, payload)))
                .isInstanceOf(MensagemInvalidaException.class);
    }

    private static String payloadValido() {
        return "{\"numeroProcesso\": \"0001234-03.2026.8.26.0100\", \"dataDisponibilizacao\": \"2026-03-09\","
                + " \"prazoEmDias\": 15}";
    }

    private static String envelope(String tipo, int versao, String payload) {
        return """
                {"eventId": "%s", "eventType": "%s", "eventVersion": %d, "occurredAt": "2026-03-09T10:00:00Z",
                 "payload": %s}
                """.formatted(EVENT_ID, tipo, versao, payload);
    }
}
