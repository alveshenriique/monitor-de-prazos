package com.monitordeprazos.prazos.domain.model;

import java.time.LocalDate;

/**
 * Período cadastrado que altera a contagem de prazo, como um feriado local, uma portaria do tribunal
 * ou uma indisponibilidade do sistema. As datas inicial e final fazem parte do período.
 */
public record Suspensao(LocalDate inicio, LocalDate fim, TipoSuspensao tipo, String motivo) {

    public Suspensao {
        if (inicio == null || fim == null) {
            throw new SuspensaoInvalidaException("As datas inicial e final da suspensão são obrigatórias.");
        }
        if (fim.isBefore(inicio)) {
            throw new SuspensaoInvalidaException(
                    "A data final %s é anterior à data inicial %s.".formatted(fim, inicio));
        }
        if (tipo == null) {
            throw new SuspensaoInvalidaException("O tipo da suspensão é obrigatório.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new SuspensaoInvalidaException("O motivo da suspensão é obrigatório.");
        }
    }

    public static Suspensao doDia(LocalDate data, TipoSuspensao tipo, String motivo) {
        return new Suspensao(data, data, tipo, motivo);
    }

    public boolean contem(LocalDate data) {
        return !data.isBefore(inicio) && !data.isAfter(fim);
    }
}
