package com.monitordeprazos.notificacao.application.port.out;

import java.time.Instant;
import java.util.UUID;

/**
 * Eventos já processados por este serviço, para descartar entregas repetidas.
 */
public interface RegistroDeEventosProcessados {

    /**
     * Marca o evento como processado na transação corrente.
     *
     * @return true se o evento é novo; false se já estava registrado, inclusive por uma transação
     *     concorrente que confirmou primeiro
     */
    boolean registrar(UUID eventId, String tipoEvento, Instant ocorridoEm, Instant processadoEm);
}
