package com.monitordeprazos.notificacao.adapter.in.web;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Origens que o navegador pode usar para chamar a API, em {@code notificacao.cors}. Lista vazia desliga o CORS.
 */
@ConfigurationProperties("notificacao.cors")
record CorsProperties(List<String> origensPermitidas) {

    CorsProperties {
        origensPermitidas = origensPermitidas == null ? List.of()
                : origensPermitidas.stream().map(String::strip).filter(origem -> !origem.isEmpty()).toList();
    }
}
