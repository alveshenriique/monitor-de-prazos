package com.monitordeprazos.prazos.adapter.in.web;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Origens que o navegador pode usar para chamar a API, em {@code prazos.cors}. Lista vazia desliga o CORS.
 */
@ConfigurationProperties("prazos.cors")
record CorsProperties(List<String> origensPermitidas) {

    CorsProperties {
        origensPermitidas = origensPermitidas == null ? List.of()
                : origensPermitidas.stream().map(String::strip).filter(origem -> !origem.isEmpty()).toList();
    }
}
