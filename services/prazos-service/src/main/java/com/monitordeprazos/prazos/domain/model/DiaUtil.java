package com.monitordeprazos.prazos.domain.model;

import java.time.LocalDate;
import java.util.Objects;

public record DiaUtil(LocalDate data) implements SituacaoDoDia {

    public DiaUtil {
        Objects.requireNonNull(data, "data");
    }
}
