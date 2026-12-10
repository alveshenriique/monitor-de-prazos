package com.monitordeprazos.prazos.domain.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Dia fora da contagem, com o motivo e uma descrição legível, como o nome do feriado.
 */
public record DiaDesconsiderado(LocalDate data, MotivoDesconsideracao motivo, String descricao)
        implements SituacaoDoDia {

    public DiaDesconsiderado {
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(motivo, "motivo");
        Objects.requireNonNull(descricao, "descricao");
    }
}
