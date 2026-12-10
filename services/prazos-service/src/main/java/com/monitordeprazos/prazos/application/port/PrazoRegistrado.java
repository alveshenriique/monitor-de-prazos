package com.monitordeprazos.prazos.application.port;

import com.monitordeprazos.prazos.domain.model.Prazo;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Prazo calculado e registrado, com a identidade e o momento do registro.
 */
public record PrazoRegistrado(UUID id, Instant registradoEm, Prazo prazo) {

    public PrazoRegistrado {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(registradoEm, "registradoEm");
        Objects.requireNonNull(prazo, "prazo");
    }
}
