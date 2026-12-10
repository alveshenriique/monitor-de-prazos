package com.monitordeprazos.prazos.domain.model;

/**
 * Número de processo fora do padrão CNJ ou com dígito verificador inválido.
 */
public final class NumeroProcessoInvalidoException extends DominioException {

    public NumeroProcessoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
