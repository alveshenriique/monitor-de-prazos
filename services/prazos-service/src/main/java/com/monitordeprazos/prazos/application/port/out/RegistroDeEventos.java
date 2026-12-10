package com.monitordeprazos.prazos.application.port.out;

/**
 * Registra eventos de integração para serem entregues aos outros serviços.
 * O registro acontece na mesma transação do caso de uso que gerou o evento.
 */
public interface RegistroDeEventos {

    void registrar(EventoDeIntegracao evento);
}
