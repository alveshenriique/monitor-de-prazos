package com.monitordeprazos.prazos.domain.model;

import java.time.LocalDate;

/**
 * Intimação disponibilizada no DJe, com o prazo em dias úteis que ela abre.
 */
public record Publicacao(NumeroProcesso numeroProcesso, LocalDate dataDisponibilizacao, int prazoEmDias) {

    public Publicacao {
        if (numeroProcesso == null) {
            throw new PublicacaoInvalidaException("O número do processo é obrigatório.");
        }
        if (dataDisponibilizacao == null) {
            throw new PublicacaoInvalidaException("A data de disponibilização é obrigatória.");
        }
        if (prazoEmDias <= 0) {
            throw new PublicacaoInvalidaException(
                    "O prazo deve ser maior que zero, mas foi %d.".formatted(prazoEmDias));
        }
    }
}
