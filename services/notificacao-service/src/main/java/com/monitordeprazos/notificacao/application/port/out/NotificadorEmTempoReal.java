package com.monitordeprazos.notificacao.application.port.out;

/**
 * Avisa os clientes conectados sobre prazos novos.
 *
 * <p>Chamado dentro da transação do caso de uso. A implementação só entrega depois do commit e descarta a
 * notificação se a transação for desfeita, para nunca anunciar um prazo que não foi gravado.
 */
public interface NotificadorEmTempoReal {

    void notificar(NovoPrazoMonitorado notificacao);
}
