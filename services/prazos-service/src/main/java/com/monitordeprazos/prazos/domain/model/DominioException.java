package com.monitordeprazos.prazos.domain.model;

/**
 * Violação de uma regra de negócio do domínio de prazos.
 * A hierarquia é fechada para que os adaptadores tratem cada caso de forma exaustiva.
 */
public abstract sealed class DominioException extends RuntimeException
        permits NumeroProcessoInvalidoException, PublicacaoInvalidaException, SuspensaoInvalidaException {

    protected DominioException(String mensagem) {
        super(mensagem);
    }
}
