package com.monitordeprazos.notificacao.domain.model;

import java.time.LocalDate;

/**
 * Dia que não contou no prazo, como recebido no evento PrazoCalculado. O motivo fica como texto
 * porque o significado de cada motivo pertence ao prazos-service.
 */
public record DiaDesconsiderado(LocalDate data, String motivo, String descricao) {

    public DiaDesconsiderado {
        if (data == null || motivo == null || motivo.isBlank() || descricao == null) {
            throw new PrazoMonitoradoInvalidoException("Dia desconsiderado precisa de data, motivo e descrição.");
        }
    }
}
