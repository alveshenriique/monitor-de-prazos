package com.monitordeprazos.prazos.domain.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Prazo calculado para uma publicação.
 *
 * <p>{@code diasDesconsiderados} traz, em ordem cronológica, todos os dias sem contagem entre o dia seguinte
 * à disponibilização e o vencimento, inclusive os que deslocaram a publicação e o início da contagem.
 */
public record Prazo(
        NumeroProcesso numeroProcesso,
        LocalDate dataDisponibilizacao,
        LocalDate dataPublicacao,
        LocalDate inicioContagem,
        LocalDate vencimento,
        int diasUteis,
        List<DiaDesconsiderado> diasDesconsiderados) {

    public Prazo {
        Objects.requireNonNull(numeroProcesso, "numeroProcesso");
        Objects.requireNonNull(dataDisponibilizacao, "dataDisponibilizacao");
        Objects.requireNonNull(dataPublicacao, "dataPublicacao");
        Objects.requireNonNull(inicioContagem, "inicioContagem");
        Objects.requireNonNull(vencimento, "vencimento");
        diasDesconsiderados = List.copyOf(diasDesconsiderados);
    }
}
