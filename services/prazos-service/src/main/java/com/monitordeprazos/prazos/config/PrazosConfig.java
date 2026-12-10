package com.monitordeprazos.prazos.config;

import com.monitordeprazos.prazos.application.port.out.PrazoRepository;
import com.monitordeprazos.prazos.application.port.out.RegistroDeChaves;
import com.monitordeprazos.prazos.application.port.out.RegistroDeEventos;
import com.monitordeprazos.prazos.application.port.out.SuspensaoRepository;
import com.monitordeprazos.prazos.application.service.ConsultaDePrazosService;
import com.monitordeprazos.prazos.application.service.RegistrarPublicacaoService;
import com.monitordeprazos.prazos.application.service.SuspensaoService;
import com.monitordeprazos.prazos.domain.service.CalculadoraDePrazo;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Monta os beans de domínio e de aplicação, que não conhecem o Spring.
 */
@Configuration(proxyBeanMethods = false)
public class PrazosConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    CalculadoraDePrazo calculadoraDePrazo() {
        return new CalculadoraDePrazo();
    }

    @Bean
    RegistrarPublicacaoService registrarPublicacaoService(
            CalculadoraDePrazo calculadora,
            PrazoRepository prazoRepository,
            SuspensaoRepository suspensaoRepository,
            RegistroDeChaves registroDeChaves,
            RegistroDeEventos registroDeEventos,
            Clock clock) {
        return new RegistrarPublicacaoService(
                calculadora, prazoRepository, suspensaoRepository, registroDeChaves, registroDeEventos, clock);
    }

    @Bean
    SuspensaoService suspensaoService(SuspensaoRepository suspensaoRepository, Clock clock) {
        return new SuspensaoService(suspensaoRepository, clock);
    }

    @Bean
    ConsultaDePrazosService consultaDePrazosService(PrazoRepository prazoRepository) {
        return new ConsultaDePrazosService(prazoRepository);
    }
}
