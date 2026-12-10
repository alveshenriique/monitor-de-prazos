package com.monitordeprazos.prazos.application.port.out;

import java.time.Instant;
import java.util.UUID;

/**
 * Evento publicado para outros serviços, com os campos do envelope da seção 5 do planejamento
 * e os dados do agregado que o originou. O contrato de cada evento está em docs/EVENTOS.md.
 */
public sealed interface EventoDeIntegracao permits PrazoCalculado {

    UUID eventId();

    String eventType();

    int eventVersion();

    Instant occurredAt();

    String tipoAgregado();

    String idAgregado();

    /**
     * Chave que define a partição e garante a ordem dos eventos de um mesmo processo.
     */
    String chaveParticao();
}
