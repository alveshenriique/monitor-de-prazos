package com.monitordeprazos.notificacao.adapter.out.persistence;

import com.monitordeprazos.notificacao.application.port.out.RegistroDeEventosProcessados;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class RegistroDeEventosProcessadosAdapter implements RegistroDeEventosProcessados {

    private final EventoProcessadoJpaRepository repository;

    RegistroDeEventosProcessadosAdapter(EventoProcessadoJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean registrar(UUID eventId, String tipoEvento, Instant ocorridoEm, Instant processadoEm) {
        return repository.registrar(eventId, tipoEvento, ocorridoEm, processadoEm) == 1;
    }
}
