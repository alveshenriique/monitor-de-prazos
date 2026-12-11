package com.monitordeprazos.prazos.adapter.in.web;

import com.monitordeprazos.prazos.application.port.PrazoRegistrado;
import com.monitordeprazos.prazos.domain.model.Prazo;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

record PrazoResponse(
        UUID id,
        String numeroProcesso,
        LocalDate dataDisponibilizacao,
        LocalDate dataPublicacao,
        LocalDate inicioContagem,
        LocalDate vencimento,
        int diasUteis,
        List<DiaDesconsideradoResponse> diasDesconsiderados,
        Instant registradoEm) {

    record DiaDesconsideradoResponse(LocalDate data, String motivo, String descricao) {
    }

    static PrazoResponse de(PrazoRegistrado registrado) {
        Prazo prazo = registrado.prazo();
        return new PrazoResponse(
                registrado.id(),
                prazo.numeroProcesso().valor(),
                prazo.dataDisponibilizacao(),
                prazo.dataPublicacao(),
                prazo.inicioContagem(),
                prazo.vencimento(),
                prazo.diasUteis(),
                prazo.diasDesconsiderados().stream()
                        .map(dia -> new DiaDesconsideradoResponse(dia.data(), dia.motivo().name(), dia.descricao()))
                        .toList(),
                registrado.registradoEm());
    }
}
