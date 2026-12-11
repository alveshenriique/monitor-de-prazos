package com.monitordeprazos.notificacao;

import static org.awaitility.Awaitility.await;

import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

/**
 * Cliente de Server-Sent Events para os testes. Lê a conexão numa thread própria e guarda os eventos e os
 * comentários recebidos. Só devolve a conexão depois do comentário inicial do servidor, quando ela já está
 * registrada no canal.
 */
public final class ClienteSse implements AutoCloseable {

    public record EventoSse(String id, String nome, String dados) {
    }

    private final HttpClient http;
    private final HttpResponse<Stream<String>> resposta;
    private final List<EventoSse> eventos = new CopyOnWriteArrayList<>();
    private final List<String> comentarios = new CopyOnWriteArrayList<>();

    private ClienteSse(HttpClient http, HttpResponse<Stream<String>> resposta) {
        this.http = http;
        this.resposta = resposta;
        Thread.ofVirtual().name("cliente-sse").start(this::ler);
    }

    public static ClienteSse conectar(int porta) throws Exception {
        HttpClient http = HttpClient.newHttpClient();
        URI endereco = URI.create("http://localhost:%d/api/stream/prazos".formatted(porta));
        HttpRequest requisicao = HttpRequest.newBuilder(endereco)
                .header("Accept", "text/event-stream")
                .GET()
                .build();
        HttpResponse<Stream<String>> resposta = http.send(requisicao, HttpResponse.BodyHandlers.ofLines());
        if (resposta.statusCode() != 200) {
            throw new IllegalStateException("Conexão SSE recusada com status " + resposta.statusCode());
        }
        var cliente = new ClienteSse(http, resposta);
        await().atMost(Duration.ofSeconds(10)).until(() -> cliente.comentarios.contains("conectado"));
        return cliente;
    }

    public List<EventoSse> eventos() {
        return List.copyOf(eventos);
    }

    public List<EventoSse> eventosComId(Object id) {
        return eventos.stream().filter(evento -> String.valueOf(id).equals(evento.id())).toList();
    }

    public List<String> comentarios() {
        return List.copyOf(comentarios);
    }

    public String contentType() {
        return resposta.headers().firstValue("Content-Type").orElse("");
    }

    @Override
    public void close() {
        resposta.body().close();
        http.close();
    }

    /**
     * Interpreta o formato text/event-stream: campos até uma linha vazia formam um evento, e linhas que
     * começam com dois pontos são comentários.
     */
    private void ler() {
        String id = null;
        String nome = null;
        List<String> dados = new ArrayList<>();
        try {
            for (String linha : (Iterable<String>) resposta.body()::iterator) {
                if (linha.isEmpty()) {
                    if (!dados.isEmpty()) {
                        eventos.add(new EventoSse(id, nome, String.join("\n", dados)));
                    }
                    id = null;
                    nome = null;
                    dados = new ArrayList<>();
                } else if (linha.startsWith(":")) {
                    comentarios.add(valor(linha, 0));
                } else if (linha.startsWith("id:")) {
                    id = valor(linha, 2);
                } else if (linha.startsWith("event:")) {
                    nome = valor(linha, 5);
                } else if (linha.startsWith("data:")) {
                    dados.add(valor(linha, 4));
                }
            }
        } catch (UncheckedIOException | IllegalStateException e) {
            // A conexão foi fechada pelo teste ou pelo servidor.
        }
    }

    private static String valor(String linha, int doisPontos) {
        String valor = linha.substring(doisPontos + 1);
        return valor.startsWith(" ") ? valor.substring(1) : valor;
    }
}
