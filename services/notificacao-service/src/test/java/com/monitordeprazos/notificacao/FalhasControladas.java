package com.monitordeprazos.notificacao;

import com.monitordeprazos.notificacao.application.port.out.NotificadorEmTempoReal;
import com.monitordeprazos.notificacao.application.port.out.NovoPrazoMonitorado;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Decorador do notificador SSE real que falha um número programado de vezes por número de processo,
 * depois de o notificador agendar o envio. A falha acontece no meio da transação do caso de uso, com o
 * eventId registrado e o prazo gravado, e desfaz tudo. Processos sem falha programada passam direto.
 */
public class FalhasControladas implements NotificadorEmTempoReal {

    public static class FalhaNoMeioDaTransacao extends RuntimeException {

        FalhaNoMeioDaTransacao(String numeroProcesso) {
            super("Falha simulada no meio da transação para o processo " + numeroProcesso);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {

        @Bean
        @Primary
        FalhasControladas falhasControladas(@Qualifier("notificadorSse") NotificadorEmTempoReal real) {
            return new FalhasControladas(real);
        }
    }

    private final NotificadorEmTempoReal real;
    private final Map<String, AtomicInteger> falhasRestantes = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> chamadas = new ConcurrentHashMap<>();

    FalhasControladas(NotificadorEmTempoReal real) {
        this.real = real;
    }

    @Override
    public void notificar(NovoPrazoMonitorado notificacao) {
        String processo = notificacao.prazo().prazo().numeroProcesso();
        chamadas.computeIfAbsent(processo, p -> new AtomicInteger()).incrementAndGet();
        real.notificar(notificacao);
        AtomicInteger restantes = falhasRestantes.get(processo);
        if (restantes != null && restantes.getAndUpdate(n -> Math.max(0, n - 1)) > 0) {
            throw new FalhaNoMeioDaTransacao(processo);
        }
    }

    public void falharVezes(String numeroProcesso, int vezes) {
        falhasRestantes.put(numeroProcesso, new AtomicInteger(vezes));
    }

    public int chamadas(String numeroProcesso) {
        AtomicInteger contador = chamadas.get(numeroProcesso);
        return contador == null ? 0 : contador.get();
    }
}
