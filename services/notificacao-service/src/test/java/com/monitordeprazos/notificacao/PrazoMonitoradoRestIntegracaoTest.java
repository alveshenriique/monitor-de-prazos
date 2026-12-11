package com.monitordeprazos.notificacao;

import static com.monitordeprazos.notificacao.RelogioDeTeste.HOJE;
import static org.assertj.core.api.Assertions.assertThat;

import com.monitordeprazos.notificacao.application.port.in.PrazoCalculadoRecebido;
import com.monitordeprazos.notificacao.application.port.in.RegistrarPrazoCalculadoUseCase;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * GET /api/prazos-monitorados, Problem Details e CORS, com Postgres real.
 */
class PrazoMonitoradoRestIntegracaoTest extends TesteDeIntegracao {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private final int porta;
    private final JdbcClient jdbc;
    private final RegistrarPrazoCalculadoUseCase registrarPrazoCalculado;
    private final JsonMapper jsonMapper;

    PrazoMonitoradoRestIntegracaoTest(@LocalServerPort int porta, JdbcClient jdbc,
            RegistrarPrazoCalculadoUseCase registrarPrazoCalculado, JsonMapper jsonMapper) {
        this.porta = porta;
        this.jdbc = jdbc;
        this.registrarPrazoCalculado = registrarPrazoCalculado;
        this.jsonMapper = jsonMapper;
    }

    @AfterAll
    static void fecharCliente() {
        HTTP.close();
    }

    /**
     * Um prazo por dia, de três dias atrás até nove dias à frente: 3 vencidos, 1 vence hoje, 2 críticos,
     * 3 em atenção e 4 normais.
     */
    @BeforeEach
    void umPrazoPorDia() {
        jdbc.sql("truncate prazos_monitorados, eventos_processados").update();
        for (int dias = -3; dias <= 9; dias++) {
            var vencimento = HOJE.plusDays(dias);
            var prazo = new PrazoMonitorado(UUID.randomUUID(), NumerosCnj.novo(), vencimento.minusDays(20),
                    vencimento.minusDays(19), vencimento, 13, List.of());
            registrarPrazoCalculado.registrar(new PrazoCalculadoRecebido(UUID.randomUUID(), Instant.now(), prazo));
        }
    }

    @Test
    void listaEmOrdemDeVencimentoComAUrgenciaDeHoje() throws Exception {
        var resposta = get("/api/prazos-monitorados?tamanho=100");

        assertThat(resposta.statusCode()).isEqualTo(200);
        JsonNode corpo = jsonMapper.readTree(resposta.body());
        assertThat(corpo.path("totalItens").intValue()).isEqualTo(13);
        JsonNode itens = corpo.path("itens");
        assertThat(itens.get(0).path("vencimento").stringValue()).isEqualTo(HOJE.minusDays(3).toString());
        assertThat(itens.get(0).path("urgencia").stringValue()).isEqualTo("VENCIDO");
        assertThat(itens.get(0).path("diasCorridosAteVencimento").intValue()).isEqualTo(-3);
        assertThat(itens.get(3).path("urgencia").stringValue()).isEqualTo("VENCE_HOJE");
        assertThat(itens.get(12).path("vencimento").stringValue()).isEqualTo(HOJE.plusDays(9).toString());
        assertThat(itens.get(12).path("urgencia").stringValue()).isEqualTo("NORMAL");
    }

    @ParameterizedTest(name = "{0}: {1} prazos")
    @CsvSource({"VENCIDO, 3", "VENCE_HOJE, 1", "CRITICO, 2", "ATENCAO, 3", "NORMAL, 4"})
    void filtraPelaUrgenciaDeHoje(String urgencia, int quantidade) throws Exception {
        JsonNode corpo = jsonMapper.readTree(get("/api/prazos-monitorados?urgencia=" + urgencia).body());

        assertThat(corpo.path("totalItens").intValue()).isEqualTo(quantidade);
        assertThat(corpo.path("itens").valueStream().map(item -> item.path("urgencia").stringValue()))
                .containsOnly(urgencia);
    }

    @Test
    void paginaOResultado() throws Exception {
        JsonNode corpo = jsonMapper.readTree(get("/api/prazos-monitorados?pagina=2&tamanho=5").body());

        assertThat(corpo.path("pagina").intValue()).isEqualTo(2);
        assertThat(corpo.path("totalPaginas").intValue()).isEqualTo(3);
        assertThat(corpo.path("itens")).hasSize(3);
        assertThat(corpo.path("itens").get(0).path("vencimento").stringValue())
                .isEqualTo(HOJE.plusDays(7).toString());
    }

    @Test
    void buscaPeloNumeroDoProcessoComOuSemMascara() throws Exception {
        var prazo = new PrazoMonitorado(UUID.randomUUID(), "7654321-10.2026.8.26.0100", HOJE, HOJE.plusDays(1),
                HOJE.plusDays(30), 13, List.of());
        registrarPrazoCalculado.registrar(new PrazoCalculadoRecebido(UUID.randomUUID(), Instant.now(), prazo));

        for (String trecho : List.of("7654321-10.2026", "765432110", "8.26.0100")) {
            JsonNode corpo = jsonMapper.readTree(get("/api/prazos-monitorados?processo=" + trecho).body());
            assertThat(corpo.path("itens").valueStream().map(item -> item.path("prazoId").stringValue()))
                    .as("busca por %s", trecho)
                    .contains(prazo.prazoId().toString());
        }
        JsonNode exato = jsonMapper.readTree(get("/api/prazos-monitorados?processo=7654321-10.2026.8.26.0100").body());
        assertThat(exato.path("totalItens").intValue()).isEqualTo(1);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "processo=12ab, processo",
            "urgencia=URGENTE, urgencia",
            "pagina=-1, pagina",
            "tamanho=101, tamanho"
    })
    void parametroInvalidoDevolveProblemDetails(String consulta, String campo) throws Exception {
        var resposta = get("/api/prazos-monitorados?" + consulta);

        assertThat(resposta.statusCode()).isEqualTo(400);
        assertThat(resposta.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        JsonNode corpo = jsonMapper.readTree(resposta.body());
        assertThat(corpo.path("type").stringValue()).isEqualTo("urn:monitor-de-prazos:problema:dados-invalidos");
        assertThat(corpo.path("instance").stringValue()).isEqualTo("/api/prazos-monitorados");
        assertThat(resposta.body()).contains(campo);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"http://localhost:3000", "http://localhost:5173"})
    void corsLiberaAsOrigensConfiguradas(String origem) throws Exception {
        var permitida = preflight(origem);

        assertThat(permitida.statusCode()).isEqualTo(200);
        assertThat(permitida.headers().firstValue("Access-Control-Allow-Origin")).hasValue(origem);
    }

    @Test
    void corsRecusaOrigemNaoConfigurada() throws Exception {
        var recusada = preflight("http://outra-origem.example");

        assertThat(recusada.statusCode()).isEqualTo(403);
        assertThat(recusada.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
    }

    @Test
    void documentacaoOpenApiDescreveAsRotas() throws Exception {
        var resposta = get("/v3/api-docs");

        assertThat(resposta.statusCode()).isEqualTo(200);
        assertThat(resposta.body()).contains("/api/prazos-monitorados", "/api/stream/prazos");
    }

    private HttpResponse<String> get(String caminho) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(uri(caminho)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> preflight(String origem) throws Exception {
        var requisicao = HttpRequest.newBuilder(uri("/api/stream/prazos"))
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .header("Origin", origem)
                .header("Access-Control-Request-Method", "GET")
                .build();
        return HTTP.send(requisicao, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String caminho) {
        return URI.create("http://localhost:" + porta + caminho);
    }
}
