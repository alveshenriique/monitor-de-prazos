package com.monitordeprazos.prazos.application.port.out;

import com.monitordeprazos.prazos.application.port.PrazoRegistrado;
import com.monitordeprazos.prazos.domain.model.Prazo;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Evento emitido quando um prazo novo é calculado e registrado.
 */
public record PrazoCalculado(UUID eventId, Instant occurredAt, Payload payload) implements EventoDeIntegracao {

    public static final String TIPO = "PrazoCalculado";
    public static final int VERSAO = 1;

    public PrazoCalculado {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(payload, "payload");
    }

    public static PrazoCalculado de(PrazoRegistrado registrado, UUID eventId, Instant occurredAt) {
        Prazo prazo = registrado.prazo();
        List<DiaDesconsiderado> dias = prazo.diasDesconsiderados().stream()
                .map(dia -> new DiaDesconsiderado(dia.data(), dia.motivo().name(), dia.descricao()))
                .toList();
        return new PrazoCalculado(eventId, occurredAt, new Payload(
                registrado.id(),
                prazo.numeroProcesso().valor(),
                prazo.dataDisponibilizacao(),
                prazo.dataPublicacao(),
                prazo.inicioContagem(),
                prazo.vencimento(),
                prazo.diasUteis(),
                dias));
    }

    @Override
    public String eventType() {
        return TIPO;
    }

    @Override
    public int eventVersion() {
        return VERSAO;
    }

    @Override
    public String tipoAgregado() {
        return "Prazo";
    }

    @Override
    public String idAgregado() {
        return payload.prazoId().toString();
    }

    @Override
    public String chaveParticao() {
        return payload.numeroProcesso();
    }

    public record Payload(
            UUID prazoId,
            String numeroProcesso,
            LocalDate dataDisponibilizacao,
            LocalDate dataPublicacao,
            LocalDate inicioContagem,
            LocalDate vencimento,
            int diasUteis,
            List<DiaDesconsiderado> diasDesconsiderados) {

        public Payload {
            diasDesconsiderados = List.copyOf(diasDesconsiderados);
        }
    }

    /**
     * Dia desconsiderado no contrato do evento. O motivo é o nome de {@code MotivoDesconsideracao}.
     */
    public record DiaDesconsiderado(LocalDate data, String motivo, String descricao) {
    }
}
