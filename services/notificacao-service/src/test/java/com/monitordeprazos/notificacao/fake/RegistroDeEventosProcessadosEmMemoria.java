package com.monitordeprazos.notificacao.fake;

import com.monitordeprazos.notificacao.application.port.out.RegistroDeEventosProcessados;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class RegistroDeEventosProcessadosEmMemoria implements RegistroDeEventosProcessados {

    private final Set<UUID> processados = ConcurrentHashMap.newKeySet();

    @Override
    public boolean registrar(UUID eventId, String tipoEvento, Instant ocorridoEm, Instant processadoEm) {
        return processados.add(eventId);
    }

    public Set<UUID> todos() {
        return Set.copyOf(processados);
    }
}
