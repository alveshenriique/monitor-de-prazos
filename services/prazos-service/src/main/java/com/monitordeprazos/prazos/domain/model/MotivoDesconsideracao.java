package com.monitordeprazos.prazos.domain.model;

/**
 * Motivo pelo qual um dia fica fora da contagem do prazo.
 *
 * <p>A ordem das constantes é a precedência: quando um dia tem mais de um motivo,
 * vale o primeiro desta lista. Ela vai do motivo mais permanente ao mais específico.
 */
public enum MotivoDesconsideracao {
    FIM_DE_SEMANA,
    FERIADO_NACIONAL,
    FERIADO_FORENSE,
    RECESSO,
    SUSPENSAO
}
