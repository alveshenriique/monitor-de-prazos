package com.monitordeprazos.notificacao.application.port.out;

import com.monitordeprazos.notificacao.application.port.Pagina;
import com.monitordeprazos.notificacao.application.port.PaginaSolicitada;
import com.monitordeprazos.notificacao.domain.model.FaixaDeVencimento;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PrazoMonitoradoRepository {

    /**
     * Grava um prazo que ainda não é monitorado.
     *
     * @param eventId evento que originou o prazo
     * @param recebidoEm momento em que este serviço recebeu o evento
     */
    void salvar(PrazoMonitorado prazo, UUID eventId, Instant recebidoEm);

    boolean existe(UUID prazoId);

    /**
     * Prazos com vencimento na faixa e, se informados, com estes dígitos no número do processo sem pontos e
     * traços. Em ordem de vencimento e, no mesmo vencimento, de identificador, para a paginação ser estável.
     */
    Pagina<PrazoMonitorado> listarPorVencimento(
            FaixaDeVencimento faixa, Optional<String> digitosDoProcesso, PaginaSolicitada pagina);
}
