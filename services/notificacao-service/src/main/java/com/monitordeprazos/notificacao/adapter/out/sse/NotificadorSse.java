package com.monitordeprazos.notificacao.adapter.out.sse;

import com.monitordeprazos.notificacao.application.port.out.NotificadorEmTempoReal;
import com.monitordeprazos.notificacao.application.port.out.NovoPrazoMonitorado;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Envia o prazo novo pelo SSE só depois do commit da transação do caso de uso. Se a transação for desfeita,
 * a notificação é descartada junto, e nenhum cliente fica sabendo de um prazo que não foi gravado.
 */
@Component
class NotificadorSse implements NotificadorEmTempoReal {

    private final CanalSse canal;

    NotificadorSse(CanalSse canal) {
        this.canal = canal;
    }

    @Override
    public void notificar(NovoPrazoMonitorado notificacao) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException(
                    "A notificação em tempo real precisa de uma transação ativa para ser enviada depois do commit.");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                canal.enviar(notificacao);
            }
        });
    }
}
