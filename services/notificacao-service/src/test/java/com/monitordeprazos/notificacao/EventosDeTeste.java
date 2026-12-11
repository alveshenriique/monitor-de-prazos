package com.monitordeprazos.notificacao;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Mensagens de prazos.calculados no envelope da seção 5 do planejamento, como o prazos-service publica.
 */
public final class EventosDeTeste {

    public record PrazoCalculadoDeTeste(UUID eventId, UUID prazoId, String numeroProcesso, String json) {
    }

    private EventosDeTeste() {
    }

    public static PrazoCalculadoDeTeste prazoCalculado(String numeroProcesso, LocalDate vencimento) {
        return prazoCalculado(numeroProcesso, vencimento, 1);
    }

    public static PrazoCalculadoDeTeste prazoCalculado(String numeroProcesso, LocalDate vencimento, int versao) {
        UUID eventId = UUID.randomUUID();
        UUID prazoId = UUID.randomUUID();
        LocalDate disponibilizacao = vencimento.minusDays(21);
        String json = """
                {
                  "eventId": "%s",
                  "eventType": "PrazoCalculado",
                  "eventVersion": %d,
                  "occurredAt": "2026-12-10T14:59:00.123Z",
                  "payload": {
                    "prazoId": "%s",
                    "numeroProcesso": "%s",
                    "dataDisponibilizacao": "%s",
                    "dataPublicacao": "%s",
                    "inicioContagem": "%s",
                    "vencimento": "%s",
                    "diasUteis": 15,
                    "diasDesconsiderados": [
                      { "data": "%s", "motivo": "FIM_DE_SEMANA", "descricao": "Sábado" },
                      { "data": "%s", "motivo": "FIM_DE_SEMANA", "descricao": "Domingo" }
                    ]
                  }
                }
                """.formatted(eventId, versao, prazoId, numeroProcesso, disponibilizacao,
                disponibilizacao.plusDays(1), disponibilizacao.plusDays(2), vencimento,
                vencimento.minusDays(6), vencimento.minusDays(5));
        return new PrazoCalculadoDeTeste(eventId, prazoId, numeroProcesso, json);
    }
}
