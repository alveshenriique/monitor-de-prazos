package com.monitordeprazos.notificacao;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Números de processo distintos no formato CNJ, um por chamada, para cada teste ter os seus.
 * O dígito verificador não é calculado: este serviço só confere o formato.
 */
public final class NumerosCnj {

    private static final AtomicInteger SEQUENCIA = new AtomicInteger((int) (System.nanoTime() % 1_000_000));

    private NumerosCnj() {
    }

    public static String novo() {
        return "%07d-00.2026.8.26.0100".formatted(SEQUENCIA.incrementAndGet() % 10_000_000);
    }
}
