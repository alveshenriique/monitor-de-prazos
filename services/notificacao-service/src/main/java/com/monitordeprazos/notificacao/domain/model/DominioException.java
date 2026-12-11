package com.monitordeprazos.notificacao.domain.model;

/**
 * Violação de regra de negócio do notificacao-service. Reprocessar não adianta.
 */
public abstract sealed class DominioException extends RuntimeException permits PrazoMonitoradoInvalidoException {

    protected DominioException(String mensagem) {
        super(mensagem);
    }
}
