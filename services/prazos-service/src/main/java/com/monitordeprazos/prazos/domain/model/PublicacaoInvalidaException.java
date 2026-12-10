package com.monitordeprazos.prazos.domain.model;

/**
 * Publicação com dados ausentes ou prazo inválido.
 */
public final class PublicacaoInvalidaException extends DominioException {

    public PublicacaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
