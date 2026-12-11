package com.monitordeprazos.notificacao.domain.service;

import com.monitordeprazos.notificacao.domain.model.FaixaDeVencimento;
import com.monitordeprazos.notificacao.domain.model.Urgencia;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Classifica prazos pela urgência no dia de hoje, segundo o relógio e o fuso do {@link Clock} recebido.
 */
public final class CalculadoraDeUrgencia {

    private final Clock clock;

    public CalculadoraDeUrgencia(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public LocalDate hoje() {
        return LocalDate.now(clock);
    }

    public Urgencia urgenciaDe(LocalDate vencimento) {
        return Urgencia.de(vencimento, hoje());
    }

    public FaixaDeVencimento faixaDe(Urgencia urgencia) {
        return urgencia.faixa(hoje());
    }
}
