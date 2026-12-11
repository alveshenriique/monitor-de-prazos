package com.monitordeprazos.notificacao.domain.model;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Intervalo fechado de datas de vencimento. Um limite vazio deixa o intervalo aberto daquele lado.
 */
public record FaixaDeVencimento(Optional<LocalDate> desde, Optional<LocalDate> ate) {

    public static FaixaDeVencimento qualquer() {
        return new FaixaDeVencimento(Optional.empty(), Optional.empty());
    }

    public boolean contem(LocalDate vencimento) {
        return desde.map(inicio -> !vencimento.isBefore(inicio)).orElse(true)
                && ate.map(fim -> !vencimento.isAfter(fim)).orElse(true);
    }
}
