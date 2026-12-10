package com.monitordeprazos.prazos.domain.model;

import java.time.LocalDate;

/**
 * Resposta do calendário forense para uma data: dia útil pleno ou dia com uma restrição e o seu motivo.
 */
public sealed interface SituacaoDoDia permits DiaUtil, DiaComRestricao {

    LocalDate data();
}
