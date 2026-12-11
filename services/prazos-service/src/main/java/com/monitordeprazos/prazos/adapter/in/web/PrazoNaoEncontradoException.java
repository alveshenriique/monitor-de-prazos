package com.monitordeprazos.prazos.adapter.in.web;

import java.util.UUID;

/**
 * Prazo pedido por id que não existe. Gera 404.
 */
class PrazoNaoEncontradoException extends RuntimeException {

    PrazoNaoEncontradoException(UUID id) {
        super("Não existe prazo com id %s.".formatted(id));
    }
}
