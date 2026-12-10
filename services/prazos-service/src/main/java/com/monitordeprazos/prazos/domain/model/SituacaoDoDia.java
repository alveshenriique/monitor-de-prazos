package com.monitordeprazos.prazos.domain.model;

import java.time.LocalDate;

/**
 * Resposta do calendário forense para uma data: dia útil ou dia desconsiderado com o seu motivo.
 */
public sealed interface SituacaoDoDia permits DiaUtil, DiaDesconsiderado {

    LocalDate data();
}
