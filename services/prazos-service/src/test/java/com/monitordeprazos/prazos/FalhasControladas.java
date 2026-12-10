package com.monitordeprazos.prazos;

import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoCommand;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoUseCase;
import com.monitordeprazos.prazos.application.port.in.ResultadoDoRegistro;
import com.monitordeprazos.prazos.application.service.RegistrarPublicacaoService;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Decorador do caso de uso real que conta as chamadas por número de processo e falha um número
 * programado de vezes, simulando uma falha transitória como o banco fora do ar.
 * Processos sem falha programada passam direto para o caso de uso.
 */
public class FalhasControladas implements RegistrarPublicacaoUseCase {

    public static class FalhaTransitoriaSimulada extends RuntimeException {

        FalhaTransitoriaSimulada(String numeroProcesso) {
            super("Falha transitória simulada para o processo " + numeroProcesso);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {

        @Bean
        @Primary
        FalhasControladas falhasControladas(RegistrarPublicacaoService real) {
            return new FalhasControladas(real);
        }
    }

    private final RegistrarPublicacaoUseCase real;
    private final Map<String, AtomicInteger> falhasRestantes = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> chamadas = new ConcurrentHashMap<>();

    FalhasControladas(RegistrarPublicacaoUseCase real) {
        this.real = real;
    }

    @Override
    public ResultadoDoRegistro registrar(RegistrarPublicacaoCommand comando) {
        String processo = comando.numeroProcesso();
        chamadas.computeIfAbsent(processo, p -> new AtomicInteger()).incrementAndGet();
        AtomicInteger restantes = falhasRestantes.get(processo);
        if (restantes != null && restantes.getAndUpdate(n -> Math.max(0, n - 1)) > 0) {
            throw new FalhaTransitoriaSimulada(processo);
        }
        return real.registrar(comando);
    }

    public void falharVezes(String numeroProcesso, int vezes) {
        falhasRestantes.put(numeroProcesso, new AtomicInteger(vezes));
    }

    public int chamadas(String numeroProcesso) {
        AtomicInteger contador = chamadas.get(numeroProcesso);
        return contador == null ? 0 : contador.get();
    }
}
