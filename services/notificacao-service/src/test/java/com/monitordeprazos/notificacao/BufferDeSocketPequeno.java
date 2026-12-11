package com.monitordeprazos.notificacao;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.tomcat.ConfigurableTomcatWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;

/**
 * Reduz o buffer de envio dos sockets do Tomcat nos testes. Assim um cliente que não lê o stream SSE trava
 * o envio depois de poucos eventos, sem o teste precisar publicar megabytes.
 */
@TestConfiguration(proxyBeanMethods = false)
public class BufferDeSocketPequeno {

    static final int BYTES = 8 * 1024;

    @Bean
    WebServerFactoryCustomizer<ConfigurableTomcatWebServerFactory> bufferDeEnvioPequeno() {
        return fabrica -> fabrica.addConnectorCustomizers(
                conector -> conector.setProperty("socket.txBufSize", String.valueOf(BYTES)));
    }
}
