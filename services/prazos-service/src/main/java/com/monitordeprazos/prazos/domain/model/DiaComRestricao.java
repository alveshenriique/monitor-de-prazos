package com.monitordeprazos.prazos.domain.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Dia que não é útil pleno. O efeito sobre a publicação e a contagem depende do motivo.
 */
public record DiaComRestricao(LocalDate data, MotivoDesconsideracao motivo, String descricao)
        implements SituacaoDoDia {

    public DiaComRestricao {
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(motivo, "motivo");
        Objects.requireNonNull(descricao, "descricao");
    }
}
