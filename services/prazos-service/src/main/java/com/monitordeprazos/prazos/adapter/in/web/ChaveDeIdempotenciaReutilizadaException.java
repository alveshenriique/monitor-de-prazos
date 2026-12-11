package com.monitordeprazos.prazos.adapter.in.web;

/**
 * Idempotency-Key já usada com outro conteúdo. Gera 422.
 */
class ChaveDeIdempotenciaReutilizadaException extends RuntimeException {

    ChaveDeIdempotenciaReutilizadaException(String chave) {
        super(("A Idempotency-Key %s já foi usada com outro número de processo, data de disponibilização "
                + "ou prazo. Use uma chave nova para um pedido diferente.").formatted(chave));
    }
}
