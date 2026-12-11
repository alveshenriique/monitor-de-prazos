package com.monitordeprazos.notificacao.application.port.in;

public interface RegistrarPrazoCalculadoUseCase {

    /**
     * Passa a monitorar o prazo do evento. Um eventId já processado é descartado sem erro.
     */
    ResultadoDoRecebimento registrar(PrazoCalculadoRecebido evento);
}
