package com.monitordeprazos.prazos.application.port.out;

import java.util.Objects;
import java.util.UUID;

/**
 * Chave de idempotência já processada: o prazo que ela gerou e o hash do conteúdo do pedido original.
 */
public record ChaveRegistrada(UUID prazoId, String hashDoConteudo) {

    public ChaveRegistrada {
        Objects.requireNonNull(prazoId, "prazoId");
        Objects.requireNonNull(hashDoConteudo, "hashDoConteudo");
    }
}
