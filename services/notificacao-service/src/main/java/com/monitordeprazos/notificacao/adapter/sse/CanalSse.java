package com.monitordeprazos.notificacao.adapter.sse;

import com.monitordeprazos.notificacao.application.port.out.NovoPrazoMonitorado;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter.DataWithMediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Conexões SSE abertas nesta instância e o envio assíncrono para elas.
 *
 * <p>Quem publica um evento, como a thread do consumidor Kafka ou a do heartbeat, só coloca o evento na fila
 * de cada conexão e nunca espera um cliente. O envio roda num executor próprio, de threads virtuais, com no
 * máximo uma tarefa por conexão. Um cliente que não lê o stream enche a sua fila e é desconectado; ao
 * reconectar, ele busca a lista pela API.
 *
 * <p>As conexões ficam em memória, então cada instância só alcança os clientes conectados a ela.
 *
 * <p>No desligamento, o canal encerra as conexões antes do desligamento gracioso do servidor web, que
 * esperaria pelas requisições SSE abertas até o limite da fase.
 */
@Component
class CanalSse implements SmartLifecycle {

    static final String EVENTO_PRAZO_MONITORADO = "prazo-monitorado";

    private static final Logger log = LoggerFactory.getLogger(CanalSse.class);

    private final Set<ConexaoSse> conexoes = ConcurrentHashMap.newKeySet();
    private final ExecutorService executor =
            Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("sse-envio-", 0).factory());
    private final SseProperties properties;
    private final Counter desconexoesPorFilaCheia;
    private final Counter desconexoesPorFalhaNoEnvio;
    private volatile boolean ativo;

    CanalSse(SseProperties properties, MeterRegistry metricas) {
        this.properties = properties;
        Gauge.builder("notificacao.sse.conexoes", conexoes, Set::size)
                .description("Conexões SSE abertas nesta instância")
                .register(metricas);
        this.desconexoesPorFilaCheia = desconexoes(metricas, "fila-cheia");
        this.desconexoesPorFalhaNoEnvio = desconexoes(metricas, "falha-no-envio");
    }

    private static Counter desconexoes(MeterRegistry metricas, String motivo) {
        return Counter.builder("notificacao.sse.desconexoes")
                .description("Conexões SSE encerradas pelo servidor")
                .tag("motivo", motivo)
                .register(metricas);
    }

    SseEmitter conectar() throws IOException {
        var emitter = new SseEmitter(properties.duracaoMaximaDaConexao().toMillis());
        var conexao = new ConexaoSse(emitter, properties.filaPorCliente());
        emitter.onCompletion(() -> conexoes.remove(conexao));
        emitter.onTimeout(() -> {
            conexoes.remove(conexao);
            emitter.complete();
        });
        emitter.onError(erro -> conexoes.remove(conexao));
        // Antes de a rota devolver o emitter, o Spring guarda o envio e o escreve junto com a resposta.
        // O primeiro envio confirma a conexão ao cliente e informa a espera antes de reconectar.
        emitter.send(SseEmitter.event()
                .reconnectTime(properties.esperaParaReconectar().toMillis())
                .comment("conectado"));
        conexoes.add(conexao);
        return emitter;
    }

    void enviar(NovoPrazoMonitorado notificacao) {
        publicar(SseEmitter.event()
                .id(notificacao.eventId().toString())
                .name(EVENTO_PRAZO_MONITORADO)
                .data(PrazoMonitoradoSse.de(notificacao.prazo()), MediaType.APPLICATION_JSON)
                .build());
    }

    @Scheduled(fixedRateString = "${notificacao.sse.intervalo-do-heartbeat}",
            initialDelayString = "${notificacao.sse.intervalo-do-heartbeat}")
    void heartbeat() {
        publicar(SseEmitter.event().comment("heartbeat").build());
    }

    @Override
    public void start() {
        ativo = true;
    }

    /**
     * Encerra as conexões abertas. A fase padrão faz esta parada acontecer antes do desligamento gracioso do
     * servidor web.
     */
    @Override
    public void stop() {
        ativo = false;
        for (ConexaoSse conexao : conexoes) {
            conexoes.remove(conexao);
            executar(conexao::encerrar);
        }
    }

    @Override
    public boolean isRunning() {
        return ativo;
    }

    @PreDestroy
    void liberarExecutor() {
        executor.shutdownNow();
    }

    /**
     * Coloca o evento, já montado, na fila de cada conexão. Não bloqueia: uma fila cheia desconecta o cliente.
     */
    private void publicar(Set<DataWithMediaType> evento) {
        for (ConexaoSse conexao : conexoes) {
            if (conexao.enfileirar(evento)) {
                agendarEnvio(conexao);
            } else {
                descartar(conexao, desconexoesPorFilaCheia, "fila cheia");
            }
        }
    }

    private void agendarEnvio(ConexaoSse conexao) {
        if (conexao.reservarEnvio()) {
            executar(() -> {
                try {
                    conexao.enviarPendentes();
                } catch (IOException | IllegalStateException e) {
                    descartar(conexao, desconexoesPorFalhaNoEnvio, "falha no envio: " + e.getMessage());
                }
            });
        }
    }

    /**
     * Tira a conexão do canal na hora e encerra no executor, porque encerrar pode esperar um envio em
     * andamento para o mesmo cliente.
     */
    private void descartar(ConexaoSse conexao, Counter contador, String motivo) {
        if (conexoes.remove(conexao)) {
            contador.increment();
            log.debug("Conexão SSE descartada por {}", motivo);
            executar(conexao::encerrar);
        }
    }

    /**
     * Depois do {@link #encerrar}, o executor recusa tarefas novas, e o evento é descartado.
     */
    private void executar(Runnable tarefa) {
        try {
            executor.execute(tarefa);
        } catch (RejectedExecutionException e) {
            log.debug("Envio SSE descartado: o canal está encerrando");
        }
    }
}
