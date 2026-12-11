package com.monitordeprazos.notificacao.adapter.sse;

import io.swagger.v3.oas.annotations.Operation;
import java.io.IOException;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/stream")
@Tag(name = "Tempo real", description = "Prazos novos em Server-Sent Events.")
class StreamController {

    private final CanalSse canal;

    StreamController(CanalSse canal) {
        this.canal = canal;
    }

    @GetMapping(path = "/prazos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Recebe os prazos novos em tempo real",
            description = """
                    Cada prazo que passa a ser monitorado vira um evento prazo-monitorado, com o eventId do \
                    PrazoCalculado no campo id e o prazo com a urgência de hoje no campo data. Comentários de \
                    heartbeat mantêm a conexão viva. Eventos perdidos durante uma desconexão não são reenviados: \
                    ao reconectar, o cliente busca a lista em GET /api/prazos-monitorados.""")
    SseEmitter prazos() throws IOException {
        return canal.conectar();
    }
}
