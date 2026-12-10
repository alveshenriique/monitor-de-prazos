package com.monitordeprazos.prazos.application.port.out;

import java.util.Optional;
import java.util.UUID;

/**
 * Chaves de idempotência já processadas e o prazo que cada uma gerou.
 */
public interface RegistroDeChaves {

    Optional<UUID> prazoDaChave(String chave);

    /**
     * Reserva a chave para o prazo informado. Devolve {@code false}, sem reservar, quando outra requisição
     * já registrou a mesma chave, inclusive uma concorrente que terminou depois da consulta inicial.
     */
    boolean reservar(String chave, UUID prazoId);
}
