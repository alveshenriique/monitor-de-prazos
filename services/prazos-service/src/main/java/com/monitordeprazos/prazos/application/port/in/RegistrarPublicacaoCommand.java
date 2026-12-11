package com.monitordeprazos.prazos.application.port.in;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Pedido de registro de uma publicação. Os dados chegam crus do adaptador de entrada; o domínio valida
 * o número do processo e o prazo. A chave de idempotência identifica o pedido entre reenvios.
 */
public record RegistrarPublicacaoCommand(
        String numeroProcesso, LocalDate dataDisponibilizacao, int prazoEmDias, String chaveIdempotencia) {

    public static final int TAMANHO_MAXIMO_DA_CHAVE = 255;

    public RegistrarPublicacaoCommand {
        Objects.requireNonNull(chaveIdempotencia, "chaveIdempotencia");
        if (chaveIdempotencia.isBlank() || chaveIdempotencia.length() > TAMANHO_MAXIMO_DA_CHAVE) {
            throw new IllegalArgumentException(
                    "A chave de idempotência deve ter de 1 a %d caracteres.".formatted(TAMANHO_MAXIMO_DA_CHAVE));
        }
    }
}
