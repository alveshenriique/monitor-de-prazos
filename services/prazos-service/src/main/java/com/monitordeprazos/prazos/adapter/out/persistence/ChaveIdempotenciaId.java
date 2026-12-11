package com.monitordeprazos.prazos.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
record ChaveIdempotenciaId(
        @Column(name = "canal", length = 10) String canal,
        @Column(name = "chave", length = 255) String chave) {
}
