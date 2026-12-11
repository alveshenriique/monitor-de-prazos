package com.monitordeprazos.notificacao.domain.model;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Prazo calculado pelo prazos-service e acompanhado por este serviço até o vencimento.
 */
public record PrazoMonitorado(
        UUID prazoId,
        String numeroProcesso,
        LocalDate dataPublicacao,
        LocalDate inicioContagem,
        LocalDate vencimento,
        int diasUteis,
        List<DiaDesconsiderado> diasDesconsiderados) {

    /**
     * Formato CNJ com máscara. O dígito verificador é validado pelo prazos-service, dono do número.
     */
    private static final Pattern FORMATO_CNJ = Pattern.compile("\\d{7}-\\d{2}\\.\\d{4}\\.\\d\\.\\d{2}\\.\\d{4}");

    public PrazoMonitorado {
        if (prazoId == null) {
            throw new PrazoMonitoradoInvalidoException("O identificador do prazo é obrigatório.");
        }
        if (numeroProcesso == null || !FORMATO_CNJ.matcher(numeroProcesso).matches()) {
            throw new PrazoMonitoradoInvalidoException(
                    "O número do processo deve estar no formato CNJ NNNNNNN-DD.AAAA.J.TR.OOOO: %s."
                            .formatted(numeroProcesso));
        }
        if (dataPublicacao == null || inicioContagem == null || vencimento == null) {
            throw new PrazoMonitoradoInvalidoException("Publicação, início da contagem e vencimento são obrigatórios.");
        }
        if (inicioContagem.isBefore(dataPublicacao) || vencimento.isBefore(inicioContagem)) {
            throw new PrazoMonitoradoInvalidoException(
                    "As datas devem seguir a ordem publicação, início da contagem e vencimento: %s, %s, %s."
                            .formatted(dataPublicacao, inicioContagem, vencimento));
        }
        if (diasUteis <= 0) {
            throw new PrazoMonitoradoInvalidoException(
                    "O prazo deve ter pelo menos um dia útil, mas tem %d.".formatted(diasUteis));
        }
        if (diasDesconsiderados == null) {
            throw new PrazoMonitoradoInvalidoException("A lista de dias desconsiderados é obrigatória.");
        }
        diasDesconsiderados = List.copyOf(diasDesconsiderados);
    }
}
