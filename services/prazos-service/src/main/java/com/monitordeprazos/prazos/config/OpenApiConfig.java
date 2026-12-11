package com.monitordeprazos.prazos.config;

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
                .title("prazos-service")
                .version("v1")
                .description("Registro de publicações, cálculo de prazos processuais e cadastro de suspensões."));
    }
}
