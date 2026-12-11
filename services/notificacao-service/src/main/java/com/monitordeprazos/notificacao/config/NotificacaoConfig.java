package com.monitordeprazos.notificacao.config;

import com.monitordeprazos.notificacao.application.port.out.NotificadorEmTempoReal;
import com.monitordeprazos.notificacao.application.port.out.PrazoMonitoradoRepository;
import com.monitordeprazos.notificacao.application.port.out.RegistroDeEventosProcessados;
import com.monitordeprazos.notificacao.application.service.ConsultaDePrazosMonitoradosService;
import com.monitordeprazos.notificacao.application.service.RegistrarPrazoCalculadoService;
import com.monitordeprazos.notificacao.domain.service.CalculadoraDeUrgencia;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Monta os beans de domínio e de aplicação, que não conhecem o Spring.
 */
@Configuration(proxyBeanMethods = false)
public class NotificacaoConfig {

    /**
     * Relógio no fuso dos prazos. A urgência depende do dia de hoje, e o dia muda à meia-noite desse fuso,
     * não à meia-noite UTC.
     */
    @Bean
    Clock clock(@Value("${notificacao.fuso-horario}") ZoneId fusoHorario) {
        return Clock.system(fusoHorario);
    }

    @Bean
    CalculadoraDeUrgencia calculadoraDeUrgencia(Clock clock) {
        return new CalculadoraDeUrgencia(clock);
    }

    @Bean
    RegistrarPrazoCalculadoService registrarPrazoCalculadoService(
            RegistroDeEventosProcessados registroDeEventos,
            PrazoMonitoradoRepository repository,
            NotificadorEmTempoReal notificador,
            CalculadoraDeUrgencia calculadoraDeUrgencia,
            Clock clock) {
        return new RegistrarPrazoCalculadoService(
                registroDeEventos, repository, notificador, calculadoraDeUrgencia, clock);
    }

    @Bean
    ConsultaDePrazosMonitoradosService consultaDePrazosMonitoradosService(
            PrazoMonitoradoRepository repository, CalculadoraDeUrgencia calculadoraDeUrgencia) {
        return new ConsultaDePrazosMonitoradosService(repository, calculadoraDeUrgencia);
    }
}
