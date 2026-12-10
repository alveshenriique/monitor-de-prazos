package com.monitordeprazos.prazos.adapter.in.web;

/**
 * Cabeçalho Idempotency-Key ausente, vazio ou longo demais. Gera 400.
 */
class ChaveDeIdempotenciaInvalidaException extends RuntimeException {

    ChaveDeIdempotenciaInvalidaException(String mensagem) {
        super(mensagem);
    }
}
