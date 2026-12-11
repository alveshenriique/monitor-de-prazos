package com.monitordeprazos.notificacao.adapter.sse;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter.DataWithMediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Uma conexão SSE com a sua fila de envio limitada. Quem enfileira nunca espera: se a fila está cheia,
 * {@link #enfileirar} devolve false. Só uma tarefa por vez esvazia a fila, o que mantém a ordem dos eventos.
 */
final class ConexaoSse {

    private final SseEmitter emitter;
    private final BlockingQueue<Set<DataWithMediaType>> fila;
    private final AtomicBoolean enviando = new AtomicBoolean();

    ConexaoSse(SseEmitter emitter, int capacidadeDaFila) {
        this.emitter = emitter;
        this.fila = new ArrayBlockingQueue<>(capacidadeDaFila);
    }

    SseEmitter emitter() {
        return emitter;
    }

    boolean enfileirar(Set<DataWithMediaType> evento) {
        return fila.offer(evento);
    }

    /**
     * Reserva o envio da fila para quem chamou. Devolve false se outra tarefa já está enviando.
     */
    boolean reservarEnvio() {
        return enviando.compareAndSet(false, true);
    }

    /**
     * Envia os eventos da fila até esvaziá-la e libera a reserva. Se um evento chegou depois do último
     * envio e antes da liberação, a reserva é retomada e o envio continua.
     */
    void enviarPendentes() throws IOException {
        do {
            Set<DataWithMediaType> evento;
            while ((evento = fila.poll()) != null) {
                emitter.send(evento);
            }
            enviando.set(false);
        } while (!fila.isEmpty() && reservarEnvio());
    }

    void encerrar() {
        try {
            emitter.complete();
        } catch (RuntimeException e) {
            // A conexão já foi encerrada pelo cliente ou pelo contêiner.
        }
    }
}
