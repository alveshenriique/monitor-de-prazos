package com.monitordeprazos.notificacao.domain.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Urgência de um prazo pelos dias corridos entre hoje e o vencimento. Este serviço não tem o calendário
 * forense, então a urgência é uma indicação visual, não uma contagem de dias úteis.
 */
public enum Urgencia {

    /** O vencimento já passou. */
    VENCIDO(Long.MIN_VALUE, -1),
    /** Vence hoje. */
    VENCE_HOJE(0, 0),
    /** Vence em 1 ou 2 dias corridos. */
    CRITICO(1, 2),
    /** Vence em 3 a 5 dias corridos. */
    ATENCAO(3, 5),
    /** Vence em mais de 5 dias corridos. */
    NORMAL(6, Long.MAX_VALUE);

    private final long minimoDeDias;
    private final long maximoDeDias;

    Urgencia(long minimoDeDias, long maximoDeDias) {
        this.minimoDeDias = minimoDeDias;
        this.maximoDeDias = maximoDeDias;
    }

    public static Urgencia de(LocalDate vencimento, LocalDate hoje) {
        long dias = ChronoUnit.DAYS.between(hoje, vencimento);
        for (Urgencia urgencia : values()) {
            if (dias >= urgencia.minimoDeDias && dias <= urgencia.maximoDeDias) {
                return urgencia;
            }
        }
        throw new IllegalStateException("Nenhuma urgência cobre %d dias.".formatted(dias));
    }

    /**
     * Vencimentos que têm esta urgência no dia informado.
     */
    public FaixaDeVencimento faixa(LocalDate hoje) {
        Optional<LocalDate> desde = minimoDeDias == Long.MIN_VALUE
                ? Optional.empty() : Optional.of(hoje.plusDays(minimoDeDias));
        Optional<LocalDate> ate = maximoDeDias == Long.MAX_VALUE
                ? Optional.empty() : Optional.of(hoje.plusDays(maximoDeDias));
        return new FaixaDeVencimento(desde, ate);
    }
}
