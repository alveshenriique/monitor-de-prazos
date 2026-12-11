package com.monitordeprazos.notificacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Relógio parado ao meio-dia de {@link #HOJE} em São Paulo.
 */
@TestConfiguration(proxyBeanMethods = false)
public class RelogioDeTeste {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    public static final LocalDate HOJE = LocalDate.of(2026, 12, 10);

    @Bean
    @Primary
    Clock relogioDeTeste() {
        return Clock.fixed(HOJE.atTime(12, 0).atZone(FUSO).toInstant(), FUSO);
    }
}
