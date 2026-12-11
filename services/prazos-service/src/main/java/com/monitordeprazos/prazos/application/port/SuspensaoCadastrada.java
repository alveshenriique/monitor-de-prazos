package com.monitordeprazos.prazos.application.port;

import com.monitordeprazos.prazos.domain.model.Suspensao;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Suspensão cadastrada, com a identidade e o momento do cadastro.
 */
public record SuspensaoCadastrada(UUID id, Instant cadastradaEm, Suspensao suspensao) {

    public SuspensaoCadastrada {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(cadastradaEm, "cadastradaEm");
        Objects.requireNonNull(suspensao, "suspensao");
    }
}
