package com.monitordeprazos.notificacao.adapter.in.kafka;

import com.monitordeprazos.notificacao.application.port.in.PrazoCalculadoRecebido;
import com.monitordeprazos.notificacao.domain.model.DiaDesconsiderado;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lê o envelope da seção 5 do planejamento com o payload de PrazoCalculado, versão 1. Campos a mais no
 * envelope ou no payload são ignorados, para o produtor poder acrescentar campos sem mudar a versão.
 * O contrato está em docs/EVENTOS.md.
 */
@Component
class PrazoCalculadoParser {

    static final String TIPO = "PrazoCalculado";
    static final int VERSAO = 1;

    private final JsonMapper jsonMapper;

    PrazoCalculadoParser(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    PrazoCalculadoRecebido ler(String mensagem) {
        if (mensagem == null || mensagem.isBlank()) {
            throw new MensagemInvalidaException("Mensagem vazia.");
        }
        JsonNode envelope;
        try {
            envelope = jsonMapper.readTree(mensagem);
        } catch (JacksonException e) {
            throw new MensagemInvalidaException("A mensagem não é um JSON válido.", e);
        }
        if (!envelope.isObject()) {
            throw new MensagemInvalidaException("O envelope deve ser um objeto JSON.");
        }
        UUID eventId = uuid(envelope, "eventId");
        String eventType = texto(envelope, "eventType");
        if (!TIPO.equals(eventType)) {
            throw new MensagemInvalidaException("eventType %s não é %s.".formatted(eventType, TIPO));
        }
        int versao = inteiro(envelope, "eventVersion");
        if (versao != VERSAO) {
            throw new MensagemInvalidaException("eventVersion %d não é suportada.".formatted(versao));
        }
        Instant ocorridoEm = instante(envelope, "occurredAt");
        JsonNode payload = envelope.path("payload");
        if (!payload.isObject()) {
            throw new MensagemInvalidaException("O campo payload é obrigatório e deve ser um objeto.");
        }
        var prazo = new PrazoMonitorado(
                uuid(payload, "prazoId"),
                texto(payload, "numeroProcesso"),
                data(payload, "dataPublicacao"),
                data(payload, "inicioContagem"),
                data(payload, "vencimento"),
                inteiro(payload, "diasUteis"),
                diasDesconsiderados(payload));
        return new PrazoCalculadoRecebido(eventId, ocorridoEm, prazo);
    }

    private static List<DiaDesconsiderado> diasDesconsiderados(JsonNode payload) {
        JsonNode lista = payload.path("diasDesconsiderados");
        if (!lista.isArray()) {
            throw new MensagemInvalidaException("O campo diasDesconsiderados é obrigatório e deve ser uma lista.");
        }
        List<DiaDesconsiderado> dias = new ArrayList<>();
        for (JsonNode dia : lista) {
            if (!dia.isObject()) {
                throw new MensagemInvalidaException("Cada item de diasDesconsiderados deve ser um objeto.");
            }
            dias.add(new DiaDesconsiderado(data(dia, "data"), texto(dia, "motivo"), texto(dia, "descricao")));
        }
        return dias;
    }

    private static String texto(JsonNode no, String campo) {
        JsonNode valor = no.path(campo);
        if (!valor.isString() || valor.stringValue().isBlank()) {
            throw new MensagemInvalidaException("O campo %s é obrigatório e deve ser texto.".formatted(campo));
        }
        return valor.stringValue();
    }

    private static int inteiro(JsonNode no, String campo) {
        JsonNode valor = no.path(campo);
        if (!valor.isInt()) {
            throw new MensagemInvalidaException("O campo %s é obrigatório e deve ser inteiro.".formatted(campo));
        }
        return valor.intValue();
    }

    private static UUID uuid(JsonNode no, String campo) {
        String valor = texto(no, campo);
        try {
            UUID uuid = UUID.fromString(valor);
            if (uuid.toString().equalsIgnoreCase(valor)) {
                return uuid;
            }
        } catch (IllegalArgumentException e) {
            throw new MensagemInvalidaException("O campo %s não é um UUID: %s.".formatted(campo, valor), e);
        }
        throw new MensagemInvalidaException("O campo %s não é um UUID: %s.".formatted(campo, valor));
    }

    private static LocalDate data(JsonNode no, String campo) {
        String valor = texto(no, campo);
        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException e) {
            throw new MensagemInvalidaException("O campo %s deve ser uma data ISO 8601.".formatted(campo), e);
        }
    }

    private static Instant instante(JsonNode no, String campo) {
        String valor = texto(no, campo);
        try {
            return Instant.parse(valor);
        } catch (DateTimeParseException e) {
            throw new MensagemInvalidaException(
                    "O campo %s deve ser um instante ISO 8601 em UTC.".formatted(campo), e);
        }
    }
}
