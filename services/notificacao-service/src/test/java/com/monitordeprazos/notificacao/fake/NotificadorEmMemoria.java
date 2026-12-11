package com.monitordeprazos.notificacao.fake;

import com.monitordeprazos.notificacao.application.port.out.NotificadorEmTempoReal;
import com.monitordeprazos.notificacao.application.port.out.NovoPrazoMonitorado;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class NotificadorEmMemoria implements NotificadorEmTempoReal {

    private final List<NovoPrazoMonitorado> enviadas = new CopyOnWriteArrayList<>();

    @Override
    public void notificar(NovoPrazoMonitorado notificacao) {
        enviadas.add(notificacao);
    }

    public List<NovoPrazoMonitorado> enviadas() {
        return List.copyOf(enviadas);
    }
}
