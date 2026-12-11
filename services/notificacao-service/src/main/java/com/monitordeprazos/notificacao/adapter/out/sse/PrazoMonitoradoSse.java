package com.monitordeprazos.notificacao.adapter.out.sse;

import com.monitordeprazos.notificacao.application.port.PrazoComUrgencia;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Corpo do evento SSE prazo-monitorado. Tem os mesmos campos de um item de GET /api/prazos-monitorados,
 * para o cliente tratar a lista e o evento do mesmo jeito.
 */
record PrazoMonitoradoSse(
        UUID prazoId,
        String numeroProcesso,
        LocalDate dataPublicacao,
        LocalDate inicioContagem,
        LocalDate vencimento,
        int diasUteis,
        List<DiaDesconsideradoSse> diasDesconsiderados,
        String urgencia,
        long diasCorridosAteVencimento) {

    record DiaDesconsideradoSse(LocalDate data, String motivo, String descricao) {
    }

    static PrazoMonitoradoSse de(PrazoComUrgencia comUrgencia) {
        PrazoMonitorado prazo = comUrgencia.prazo();
        return new PrazoMonitoradoSse(
                prazo.prazoId(),
                prazo.numeroProcesso(),
                prazo.dataPublicacao(),
                prazo.inicioContagem(),
                prazo.vencimento(),
                prazo.diasUteis(),
                prazo.diasDesconsiderados().stream()
                        .map(dia -> new DiaDesconsideradoSse(dia.data(), dia.motivo(), dia.descricao()))
                        .toList(),
                comUrgencia.urgencia().name(),
                comUrgencia.diasCorridosAteVencimento());
    }
}
