package com.monitordeprazos.notificacao.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Metadados da documentação OpenAPI servida em /v3/api-docs e /swagger-ui.html.
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    @Bean
    OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("notificacao-service")
                .version("v1")
                .description("Prazos monitorados com urgência e notificação em tempo real por Server-Sent Events."));
    }
}
