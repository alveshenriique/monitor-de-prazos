package com.monitordeprazos.prazos.domain.model;

/**
 * Suspensão com período ou motivo inválido.
 */
public final class SuspensaoInvalidaException extends DominioException {

    public SuspensaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
