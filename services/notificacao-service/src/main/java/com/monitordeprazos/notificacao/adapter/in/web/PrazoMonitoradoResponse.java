package com.monitordeprazos.notificacao.adapter.in.web;

import com.monitordeprazos.notificacao.application.port.PrazoComUrgencia;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import com.monitordeprazos.notificacao.domain.model.Urgencia;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Prazo monitorado com a urgência de hoje. Tem os mesmos campos do evento SSE prazo-monitorado.
 */
record PrazoMonitoradoResponse(
        UUID prazoId,
        String numeroProcesso,
        LocalDate dataPublicacao,
        LocalDate inicioContagem,
        LocalDate vencimento,
        int diasUteis,
        List<DiaDesconsideradoResponse> diasDesconsiderados,
        Urgencia urgencia,
        long diasCorridosAteVencimento) {

    record DiaDesconsideradoResponse(LocalDate data, String motivo, String descricao) {
    }

    static PrazoMonitoradoResponse de(PrazoComUrgencia comUrgencia) {
        PrazoMonitorado prazo = comUrgencia.prazo();
        return new PrazoMonitoradoResponse(
                prazo.prazoId(),
                prazo.numeroProcesso(),
                prazo.dataPublicacao(),
                prazo.inicioContagem(),
                prazo.vencimento(),
                prazo.diasUteis(),
                prazo.diasDesconsiderados().stream()
                        .map(dia -> new DiaDesconsideradoResponse(dia.data(), dia.motivo(), dia.descricao()))
                        .toList(),
                comUrgencia.urgencia(),
                comUrgencia.diasCorridosAteVencimento());
    }
}
