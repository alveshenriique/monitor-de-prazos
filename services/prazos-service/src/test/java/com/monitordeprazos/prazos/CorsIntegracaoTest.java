package com.monitordeprazos.prazos;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * CORS das rotas em /api para as origens de CORS_ORIGENS_PERMITIDAS.
 */
class CorsIntegracaoTest extends TesteDeIntegracao {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private final int porta;

    CorsIntegracaoTest(@LocalServerPort int porta) {
        this.porta = porta;
    }

    @AfterAll
    static void fecharCliente() {
        HTTP.close();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"http://localhost:3000", "http://localhost:5173"})
    void liberaOPostDePublicacaoParaAsOrigensConfiguradas(String origem) throws Exception {
        var resposta = preflight("/api/publicacoes", origem, "POST", "content-type,idempotency-key");

        assertThat(resposta.statusCode()).isEqualTo(200);
        assertThat(resposta.headers().firstValue("Access-Control-Allow-Origin")).hasValue(origem);
        assertThat(resposta.headers().firstValue("Access-Control-Allow-Methods").orElse(""))
                .contains("GET", "POST");
        assertThat(resposta.headers().firstValue("Access-Control-Allow-Headers").orElse("").toLowerCase())
                .contains("idempotency-key");
    }

    @Test
    void expoeOLocationNaRespostaDaRequisicaoReal() throws Exception {
        var requisicao = HttpRequest.newBuilder(uri("/api/prazos"))
                .header("Origin", "http://localhost:3000")
                .GET()
                .build();

        var resposta = HTTP.send(requisicao, HttpResponse.BodyHandlers.ofString());

        assertThat(resposta.statusCode()).isEqualTo(200);
        assertThat(resposta.headers().firstValue("Access-Control-Allow-Origin")).hasValue("http://localhost:3000");
        assertThat(resposta.headers().firstValue("Access-Control-Expose-Headers")).hasValue("Location");
    }

    @Test
    void recusaOrigemForaDaLista() throws Exception {
        var resposta = preflight("/api/publicacoes", "http://outra-origem.example", "POST", "content-type");

        assertThat(resposta.statusCode()).isEqualTo(403);
        assertThat(resposta.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
    }

    @Test
    void recusaMetodoForaDaLista() throws Exception {
        var resposta = preflight("/api/publicacoes", "http://localhost:3000", "DELETE", "content-type");

        assertThat(resposta.statusCode()).isEqualTo(403);
    }

    private HttpResponse<String> preflight(String caminho, String origem, String metodo, String cabecalhos)
            throws Exception {
        var requisicao = HttpRequest.newBuilder(uri(caminho))
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .header("Origin", origem)
                .header("Access-Control-Request-Method", metodo)
                .header("Access-Control-Request-Headers", cabecalhos)
                .build();
        return HTTP.send(requisicao, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String caminho) {
        return URI.create("http://localhost:" + porta + caminho);
    }
}
