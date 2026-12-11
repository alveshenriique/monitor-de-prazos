package com.monitordeprazos.prazos.application.port.in;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Pedido de registro de uma publicação. Os dados chegam crus do adaptador de entrada; o domínio valida
 * o número do processo e o prazo. A chave de idempotência identifica o pedido entre reenvios do mesmo canal.
 */
public record RegistrarPublicacaoCommand(
        Canal canal,
        String chaveIdempotencia,
        String numeroProcesso,
        LocalDate dataDisponibilizacao,
        int prazoEmDias) {

    public static final int TAMANHO_MAXIMO_DA_CHAVE = 255;

    public RegistrarPublicacaoCommand {
        Objects.requireNonNull(canal, "canal");
        Objects.requireNonNull(chaveIdempotencia, "chaveIdempotencia");
        if (chaveIdempotencia.isBlank() || chaveIdempotencia.length() > TAMANHO_MAXIMO_DA_CHAVE) {
            throw new IllegalArgumentException(
                    "A chave de idempotência deve ter de 1 a %d caracteres.".formatted(TAMANHO_MAXIMO_DA_CHAVE));
        }
    }

    /**
     * Forma canônica do conteúdo que define o pedido: número do processo, data de disponibilização
     * no formato ISO 8601 e prazo, separados por barra vertical. A migração V3 usa a mesma forma.
     */
    public String conteudoCanonico() {
        return numeroProcesso + "|" + dataDisponibilizacao + "|" + prazoEmDias;
    }

    /**
     * SHA-256 do conteúdo canônico em UTF-8, em hexadecimal minúsculo.
     */
    public String hashDoConteudo() {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(conteudoCanonico().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("A JVM não oferece SHA-256.", e);
        }
    }
}
