package com.monitordeprazos.prazos.adapter.in.kafka;

import com.monitordeprazos.prazos.application.port.in.Canal;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoCommand;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lê o envelope da seção 5 do planejamento com o payload de PublicacaoRecebida, versão 1,
 * e monta o comando de registro. O eventId do envelope é a chave de idempotência.
 * O contrato está em docs/EVENTOS.md.
 */
@Component
class PublicacaoRecebidaParser {

    static final String TIPO = "PublicacaoRecebida";
    static final int VERSAO = 1;

    private final JsonMapper jsonMapper;

    PublicacaoRecebidaParser(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    RegistrarPublicacaoCommand ler(String mensagem) {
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
        String eventId = texto(envelope, "eventId");
        validarUuid(eventId);
        String eventType = texto(envelope, "eventType");
        if (!TIPO.equals(eventType)) {
            throw new MensagemInvalidaException("eventType %s não é %s.".formatted(eventType, TIPO));
        }
        int versao = inteiro(envelope, "eventVersion");
        if (versao != VERSAO) {
            throw new MensagemInvalidaException("eventVersion %d não é suportada.".formatted(versao));
        }
        JsonNode payload = envelope.path("payload");
        if (!payload.isObject()) {
            throw new MensagemInvalidaException("O campo payload é obrigatório e deve ser um objeto.");
        }
        return new RegistrarPublicacaoCommand(
                Canal.KAFKA,
                eventId,
                texto(payload, "numeroProcesso"),
                data(payload, "dataDisponibilizacao"),
                inteiro(payload, "prazoEmDias"));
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

    private static LocalDate data(JsonNode no, String campo) {
        String valor = texto(no, campo);
        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException e) {
            throw new MensagemInvalidaException("O campo %s deve ser uma data ISO 8601.".formatted(campo), e);
        }
    }

    private static void validarUuid(String eventId) {
        try {
            UUID.fromString(eventId);
        } catch (IllegalArgumentException e) {
            throw new MensagemInvalidaException("eventId %s não é um UUID.".formatted(eventId), e);
        }
    }
}
