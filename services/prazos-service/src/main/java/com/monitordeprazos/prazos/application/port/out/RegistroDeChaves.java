package com.monitordeprazos.prazos.application.port.out;

import com.monitordeprazos.prazos.application.port.in.Canal;
import java.util.Optional;
import java.util.UUID;

/**
 * Chaves de idempotência já processadas, por canal, com o prazo que cada uma gerou.
 */
public interface RegistroDeChaves {

    Optional<ChaveRegistrada> buscar(Canal canal, String chave);

    /**
     * Reserva a chave do canal para o prazo informado. Devolve {@code false}, sem reservar, quando outra
     * requisição já registrou a mesma chave no mesmo canal, inclusive uma concorrente que terminou depois
     * da consulta inicial.
     */
    boolean reservar(Canal canal, String chave, String hashDoConteudo, UUID prazoId);
}
