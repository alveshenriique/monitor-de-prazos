package com.monitordeprazos.prazos;

import com.monitordeprazos.prazos.domain.model.NumeroProcesso;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Gera números CNJ válidos e distintos, para cada teste de integração ter os próprios processos
 * no banco compartilhado.
 */
public final class NumerosCnj {

    private static final AtomicInteger SEQUENCIAL = new AtomicInteger((int) (System.nanoTime() % 1_000_000));

    private NumerosCnj() {
    }

    public static String novo() {
        String sequencial = "%07d".formatted(SEQUENCIAL.incrementAndGet() % 10_000_000);
        String dv = NumeroProcesso.calcularDigitoVerificador(sequencial, "2026", "8", "26", "0100");
        return "%s-%s.2026.8.26.0100".formatted(sequencial, dv);
    }

    /**
     * Número no formato certo com o dígito verificador trocado.
     */
    public static String comDigitoInvalido() {
        String valido = novo();
        int dv = Integer.parseInt(valido.substring(8, 10));
        return valido.substring(0, 8) + "%02d".formatted((dv + 1) % 100) + valido.substring(10);
    }
}
