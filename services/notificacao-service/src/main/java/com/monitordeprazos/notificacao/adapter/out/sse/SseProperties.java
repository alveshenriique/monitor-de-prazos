package com.monitordeprazos.notificacao.adapter.out.sse;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração do canal SSE em {@code notificacao.sse}.
 *
 * @param duracaoMaximaDaConexao tempo depois do qual o servidor encerra a conexão e o cliente reconecta
 * @param intervaloDoHeartbeat intervalo entre os comentários enviados para manter a conexão viva
 * @param esperaParaReconectar espera sugerida ao cliente antes de reconectar, no campo retry do SSE
 */
@ConfigurationProperties("notificacao.sse")
record SseProperties(Duration duracaoMaximaDaConexao, Duration intervaloDoHeartbeat, Duration esperaParaReconectar) {
}
