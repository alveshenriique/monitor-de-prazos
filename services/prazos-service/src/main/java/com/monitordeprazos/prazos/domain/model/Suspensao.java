package com.monitordeprazos.prazos.domain.model;

import java.time.LocalDate;

/**
 * Período cadastrado sem contagem de prazo, como um feriado local ou uma indisponibilidade do sistema.
 * As datas inicial e final fazem parte do período.
 */
public record Suspensao(LocalDate inicio, LocalDate fim, String motivo) {

    public Suspensao {
        if (inicio == null || fim == null) {
            throw new SuspensaoInvalidaException("As datas inicial e final da suspensão são obrigatórias.");
        }
        if (fim.isBefore(inicio)) {
            throw new SuspensaoInvalidaException(
                    "A data final %s é anterior à data inicial %s.".formatted(fim, inicio));
        }
        if (motivo == null || motivo.isBlank()) {
            throw new SuspensaoInvalidaException("O motivo da suspensão é obrigatório.");
        }
    }

    public static Suspensao doDia(LocalDate data, String motivo) {
        return new Suspensao(data, data, motivo);
    }

    public boolean contem(LocalDate data) {
        return !data.isBefore(inicio) && !data.isAfter(fim);
    }
}
