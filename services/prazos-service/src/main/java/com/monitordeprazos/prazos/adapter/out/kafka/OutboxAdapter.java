package com.monitordeprazos.prazos.adapter.out.kafka;

import com.monitordeprazos.prazos.application.port.out.EventoDeIntegracao;
import com.monitordeprazos.prazos.application.port.out.PrazoCalculado;
import com.monitordeprazos.prazos.application.port.out.RegistroDeEventos;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Grava os eventos de integração na tabela outbox, na transação do caso de uso.
 * A publicação no Kafka é feita depois pelo {@link OutboxRelay}, que lê as linhas pendentes.
 * O payload gravado é o do contrato em docs/EVENTOS.md; o envelope é montado na publicação.
 */
@Component
class OutboxAdapter implements RegistroDeEventos {

    private final OutboxJpaRepository repository;
    private final JsonMapper jsonMapper;

    OutboxAdapter(OutboxJpaRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void registrar(EventoDeIntegracao evento) {
        Object payload = switch (evento) {
            case PrazoCalculado prazoCalculado -> prazoCalculado.payload();
        };
        repository.save(new OutboxEntity(
                evento.eventId(),
                evento.tipoAgregado(),
                evento.idAgregado(),
                evento.eventType(),
                evento.eventVersion(),
                evento.chaveParticao(),
                jsonMapper.writeValueAsString(payload),
                evento.occurredAt()));
    }
}
