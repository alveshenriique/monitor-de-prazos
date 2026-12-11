package com.monitordeprazos.notificacao.adapter.out.sse;

import com.monitordeprazos.notificacao.application.port.out.NovoPrazoMonitorado;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Conexões SSE abertas nesta instância. Guarda as conexões em memória, então cada instância só alcança os
 * clientes conectados a ela.
 */
@Component
class CanalSse {

    static final String EVENTO_PRAZO_MONITORADO = "prazo-monitorado";

    private static final Logger log = LoggerFactory.getLogger(CanalSse.class);

    private final Set<SseEmitter> conexoes = ConcurrentHashMap.newKeySet();
    private final SseProperties properties;

    CanalSse(SseProperties properties) {
        this.properties = properties;
    }

    SseEmitter conectar() {
        var emitter = new SseEmitter(properties.duracaoMaximaDaConexao().toMillis());
        emitter.onCompletion(() -> conexoes.remove(emitter));
        emitter.onTimeout(() -> {
            conexoes.remove(emitter);
            emitter.complete();
        });
        emitter.onError(erro -> conexoes.remove(emitter));
        conexoes.add(emitter);
        // O primeiro envio confirma a conexão ao cliente e informa a espera antes de reconectar.
        enviar(emitter, SseEmitter.event()
                .reconnectTime(properties.esperaParaReconectar().toMillis())
                .comment("conectado"));
        return emitter;
    }

    void enviar(NovoPrazoMonitorado notificacao) {
        var corpo = PrazoMonitoradoSse.de(notificacao.prazo());
        for (SseEmitter emitter : conexoes) {
            enviar(emitter, SseEmitter.event()
                    .id(notificacao.eventId().toString())
                    .name(EVENTO_PRAZO_MONITORADO)
                    .data(corpo, MediaType.APPLICATION_JSON));
        }
    }

    @Scheduled(fixedRateString = "${notificacao.sse.intervalo-do-heartbeat}",
            initialDelayString = "${notificacao.sse.intervalo-do-heartbeat}")
    void heartbeat() {
        for (SseEmitter emitter : conexoes) {
            enviar(emitter, SseEmitter.event().comment("heartbeat"));
        }
    }

    int conexoesAbertas() {
        return conexoes.size();
    }

    @PreDestroy
    void encerrar() {
        for (SseEmitter emitter : conexoes) {
            emitter.complete();
        }
        conexoes.clear();
    }

    /**
     * Uma conexão que falha no envio é descartada. O cliente reconecta e busca a lista pela API.
     */
    private void enviar(SseEmitter emitter, SseEmitter.SseEventBuilder evento) {
        try {
            emitter.send(evento);
        } catch (IOException | IllegalStateException e) {
            conexoes.remove(emitter);
            log.debug("Conexão SSE descartada após falha no envio: {}", e.getMessage());
        }
    }
}
