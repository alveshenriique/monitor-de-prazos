package com.monitordeprazos.prazos.fake;

import com.monitordeprazos.prazos.application.port.out.EventoDeIntegracao;
import com.monitordeprazos.prazos.application.port.out.RegistroDeEventos;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class RegistroDeEventosEmMemoria implements RegistroDeEventos {

    private final List<EventoDeIntegracao> eventos = new CopyOnWriteArrayList<>();

    @Override
    public void registrar(EventoDeIntegracao evento) {
        eventos.add(evento);
    }

    public List<EventoDeIntegracao> todos() {
        return List.copyOf(eventos);
    }

    public void limpar() {
        eventos.clear();
    }
}
