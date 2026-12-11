package com.monitordeprazos.prazos.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;
import com.monitordeprazos.prazos.application.service.ConsultaDePrazosService;
import com.monitordeprazos.prazos.application.service.RegistrarPublicacaoService;
import com.monitordeprazos.prazos.application.service.SuspensaoService;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import com.monitordeprazos.prazos.domain.model.TipoSuspensao;
import com.monitordeprazos.prazos.domain.service.CalculadoraDePrazo;
import com.monitordeprazos.prazos.fake.PrazoRepositoryEmMemoria;
import com.monitordeprazos.prazos.fake.RegistroDeChavesEmMemoria;
import com.monitordeprazos.prazos.fake.RegistroDeEventosEmMemoria;
import com.monitordeprazos.prazos.fake.SuspensaoRepositoryEmMemoria;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Controllers com os casos de uso reais sobre fakes em memória das portas de saída.
 */
@WebMvcTest
@Import(ControllersTest.CasosDeUso.class)
class ControllersTest {

    private static final String PROCESSO = "0001234-03.2026.8.26.0100";
    private static final String PROBLEMA = "urn:monitor-de-prazos:problema:";

    @TestConfiguration(proxyBeanMethods = false)
    static class CasosDeUso {

        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-03-09T12:00:00Z"), ZoneOffset.UTC);
        }

        @Bean
        PrazoRepositoryEmMemoria prazoRepository() {
            return new PrazoRepositoryEmMemoria();
        }

        @Bean
        SuspensaoRepositoryEmMemoria suspensaoRepository() {
            return new SuspensaoRepositoryEmMemoria();
        }

        @Bean
        RegistroDeChavesEmMemoria registroDeChaves() {
            return new RegistroDeChavesEmMemoria();
        }

        @Bean
        RegistroDeEventosEmMemoria registroDeEventos() {
            return new RegistroDeEventosEmMemoria();
        }

        @Bean
        RegistrarPublicacaoService registrarPublicacaoService(PrazoRepositoryEmMemoria prazos,
                SuspensaoRepositoryEmMemoria suspensoes, RegistroDeChavesEmMemoria chaves,
                RegistroDeEventosEmMemoria eventos, Clock clock) {
            return new RegistrarPublicacaoService(new CalculadoraDePrazo(), prazos, suspensoes, chaves, eventos, clock);
        }

        @Bean
        SuspensaoService suspensaoService(SuspensaoRepositoryEmMemoria suspensoes, Clock clock) {
            return new SuspensaoService(suspensoes, clock);
        }

        @Bean
        ConsultaDePrazosService consultaDePrazosService(PrazoRepositoryEmMemoria prazos) {
            return new ConsultaDePrazosService(prazos);
        }
    }

    private final MockMvcTester mvc;
    private final PrazoRepositoryEmMemoria prazos;
    private final SuspensaoRepositoryEmMemoria suspensoes;
    private final RegistroDeChavesEmMemoria chaves;
    private final RegistroDeEventosEmMemoria eventos;

    ControllersTest(MockMvcTester mvc, PrazoRepositoryEmMemoria prazos, SuspensaoRepositoryEmMemoria suspensoes,
            RegistroDeChavesEmMemoria chaves, RegistroDeEventosEmMemoria eventos) {
        this.mvc = mvc;
        this.prazos = prazos;
        this.suspensoes = suspensoes;
        this.chaves = chaves;
        this.eventos = eventos;
    }

    @BeforeEach
    void limparFakes() {
        prazos.limpar();
        suspensoes.limpar();
        chaves.limpar();
        eventos.limpar();
    }

    @Test
    void primeiroPostRespondeCreatedComLocationERepeticaoRespondeOkComOMesmoCorpo() {
        String chave = UUID.randomUUID().toString();

        MvcTestResult primeiro = postarPublicacao(chave, publicacao(PROCESSO, "2026-03-09", "15"));
        MvcTestResult repetido = postarPublicacao(chave, publicacao(PROCESSO, "2026-03-09", "15"));

        assertThat(primeiro).hasStatus(HttpStatus.CREATED);
        String id = primeiro.getResponse().getHeader("Location").replace("/api/prazos/", "");
        assertThat(primeiro).bodyJson()
                .hasPathSatisfying("$.id", valor -> valor.assertThat().isEqualTo(id))
                .hasPathSatisfying("$.numeroProcesso", valor -> valor.assertThat().isEqualTo(PROCESSO))
                .hasPathSatisfying("$.dataPublicacao", valor -> valor.assertThat().isEqualTo("2026-03-10"))
                .hasPathSatisfying("$.inicioContagem", valor -> valor.assertThat().isEqualTo("2026-03-11"))
                .hasPathSatisfying("$.diasUteis", valor -> valor.assertThat().isEqualTo(15));
        assertThat(repetido).hasStatus(HttpStatus.OK);
        assertThat(repetido.getResponse().getHeader("Location")).isNull();
        assertThat(repetido).bodyJson().isStrictlyEqualTo(corpo(primeiro));
    }

    @Test
    void consultaOPrazoCriadoPeloId() {
        MvcTestResult criado = postarPublicacao("consulta-1", publicacao(PROCESSO, "2026-03-09", "15"));
        String location = criado.getResponse().getHeader("Location");

        MvcTestResult consulta = mvc.get().uri(location).exchange();

        assertThat(consulta).hasStatusOk();
        assertThat(consulta).bodyJson().isStrictlyEqualTo(corpo(criado));
    }

    @Test
    void listaOsPrazosEmOrdemDeVencimentoComPaginacao() {
        postarPublicacao("lista-1", publicacao(PROCESSO, "2026-03-09", "30"));
        postarPublicacao("lista-2", publicacao(PROCESSO, "2026-03-09", "5"));
        postarPublicacao("lista-3", publicacao(PROCESSO, "2026-03-09", "15"));

        MvcTestResult pagina = mvc.get().uri("/api/prazos?pagina=0&tamanho=2").exchange();

        assertThat(pagina).hasStatusOk();
        assertThat(pagina).bodyJson()
                .hasPathSatisfying("$.itens.length()", valor -> valor.assertThat().isEqualTo(2))
                .hasPathSatisfying("$.itens[0].diasUteis", valor -> valor.assertThat().isEqualTo(5))
                .hasPathSatisfying("$.itens[1].diasUteis", valor -> valor.assertThat().isEqualTo(15))
                .hasPathSatisfying("$.pagina", valor -> valor.assertThat().isEqualTo(0))
                .hasPathSatisfying("$.tamanho", valor -> valor.assertThat().isEqualTo(2))
                .hasPathSatisfying("$.totalItens", valor -> valor.assertThat().isEqualTo(3))
                .hasPathSatisfying("$.totalPaginas", valor -> valor.assertThat().isEqualTo(2));
    }

    @Test
    void cadastraEListaSuspensoes() {
        MvcTestResult cadastro = mvc.post().uri("/api/suspensoes").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"inicio": "2026-03-11", "fim": "2026-03-12", "tipo": "SUSPENSAO_DE_PRAZO",
                         "motivo": "Portaria 12/2026"}
                        """)
                .exchange();

        assertThat(cadastro).hasStatus(HttpStatus.CREATED);
        assertThat(cadastro).bodyJson()
                .hasPathSatisfying("$.tipo", valor -> valor.assertThat().isEqualTo("SUSPENSAO_DE_PRAZO"))
                .hasPathSatisfying("$.cadastradaEm", valor -> valor.assertThat().isEqualTo("2026-03-09T12:00:00Z"));
        assertThat(mvc.get().uri("/api/suspensoes").exchange()).bodyJson()
                .hasPathSatisfying("$.length()", valor -> valor.assertThat().isEqualTo(1))
                .hasPathSatisfying("$[0].motivo", valor -> valor.assertThat().isEqualTo("Portaria 12/2026"));
    }

    @Test
    void prazoCalculadoRespeitaASuspensaoCadastrada() {
        suspensoes.salvar(new SuspensaoCadastrada(UUID.randomUUID(), Instant.EPOCH, Suspensao.doDia(
                LocalDate.of(2026, 3, 11), TipoSuspensao.SUSPENSAO_DE_PRAZO, "Portaria 12/2026")));

        MvcTestResult resultado = postarPublicacao("suspensao-1", publicacao(PROCESSO, "2026-03-09", "15"));

        assertThat(resultado).bodyJson()
                .hasPathSatisfying("$.inicioContagem", valor -> valor.assertThat().isEqualTo("2026-03-12"))
                .hasPathSatisfying("$.diasDesconsiderados[?(@.data == '2026-03-11')].motivo",
                        valor -> valor.assertThat().asArray().containsExactly("SUSPENSAO_DE_PRAZO"));
    }

    @Test
    void postSemIdempotencyKeyResponde400() {
        MvcTestResult resultado = mvc.post().uri("/api/publicacoes").contentType(MediaType.APPLICATION_JSON)
                .content(publicacao(PROCESSO, "2026-03-09", "15")).exchange();

        assertProblema(resultado, HttpStatus.BAD_REQUEST, "chave-de-idempotencia-invalida");
        assertThat(resultado).bodyJson().hasPathSatisfying("$.detail",
                valor -> valor.assertThat().asString().contains("Idempotency-Key"));
    }

    @ParameterizedTest(name = "chave \"{0}\"")
    @CsvSource({"'   '", "''"})
    void idempotencyKeyEmBrancoResponde400(String chave) {
        assertProblema(postarPublicacao(chave, publicacao(PROCESSO, "2026-03-09", "15")),
                HttpStatus.BAD_REQUEST, "chave-de-idempotencia-invalida");
    }

    @Test
    void idempotencyKeyLongaDemaisResponde400() {
        assertProblema(postarPublicacao("x".repeat(256), publicacao(PROCESSO, "2026-03-09", "15")),
                HttpStatus.BAD_REQUEST, "chave-de-idempotencia-invalida");
    }

    @Test
    void idempotencyKeyReutilizadaComOutroConteudoResponde422() {
        String chave = UUID.randomUUID().toString();
        postarPublicacao(chave, publicacao(PROCESSO, "2026-03-09", "15"));

        MvcTestResult reuso = postarPublicacao(chave, publicacao(PROCESSO, "2026-03-09", "10"));

        assertProblema(reuso, HttpStatus.UNPROCESSABLE_CONTENT, "chave-de-idempotencia-reutilizada");
        assertThat(reuso).bodyJson().hasPathSatisfying("$.detail",
                valor -> valor.assertThat().asString().contains(chave));
        assertThat(prazos.todos()).hasSize(1);
    }

    @Test
    void jsonMalformadoResponde400() {
        assertProblema(postarPublicacao("malformado-1", "{\"numeroProcesso\": "),
                HttpStatus.BAD_REQUEST, "requisicao-malformada");
    }

    @Test
    void dataEmFormatoInvalidoResponde400() {
        assertProblema(postarPublicacao("data-1", publicacao(PROCESSO, "09/03/2026", "15")),
                HttpStatus.BAD_REQUEST, "requisicao-malformada");
    }

    @Test
    void campoObrigatorioAusenteResponde400ComOsCampos() {
        MvcTestResult resultado = postarPublicacao("ausente-1", "{\"numeroProcesso\": \"%s\"}".formatted(PROCESSO));

        assertProblema(resultado, HttpStatus.BAD_REQUEST, "dados-invalidos");
        assertThat(resultado).bodyJson().hasPathSatisfying("$.erros[*].campo",
                valor -> valor.assertThat().asArray().containsExactly("dataDisponibilizacao", "prazoEmDias"));
    }

    /**
     * Art. 1º da Resolução CNJ 65/2008: o número único tem dígito verificador calculado pelo módulo 97.
     */
    @Test
    void numeroCnjInvalidoResponde422() {
        MvcTestResult resultado = postarPublicacao(
                "cnj-1", publicacao("0001234-99.2026.8.26.0100", "2026-03-09", "15"));

        assertProblema(resultado, HttpStatus.UNPROCESSABLE_CONTENT, "numero-processo-invalido");
    }

    /**
     * Art. 219 do CPC: o prazo é contado em dias úteis e precisa ter pelo menos um dia.
     */
    @Test
    void prazoZeroResponde422() {
        assertProblema(postarPublicacao("zero-1", publicacao(PROCESSO, "2026-03-09", "0")),
                HttpStatus.UNPROCESSABLE_CONTENT, "publicacao-invalida");
    }

    @Test
    void suspensaoComFimAntesDoInicioResponde422() {
        MvcTestResult resultado = mvc.post().uri("/api/suspensoes").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"inicio": "2026-03-12", "fim": "2026-03-11", "tipo": "SUSPENSAO_DE_PRAZO", "motivo": "x"}
                        """)
                .exchange();

        assertProblema(resultado, HttpStatus.UNPROCESSABLE_CONTENT, "suspensao-invalida");
    }

    @Test
    void tipoDeSuspensaoDesconhecidoResponde400() {
        MvcTestResult resultado = mvc.post().uri("/api/suspensoes").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"inicio": "2026-03-11", "fim": "2026-03-11", "tipo": "FERIAS", "motivo": "x"}
                        """)
                .exchange();

        assertProblema(resultado, HttpStatus.BAD_REQUEST, "requisicao-malformada");
    }

    @Test
    void prazoInexistenteResponde404() {
        assertProblema(mvc.get().uri("/api/prazos/" + UUID.randomUUID()).exchange(),
                HttpStatus.NOT_FOUND, "prazo-nao-encontrado");
    }

    @Test
    void idQueNaoEUuidResponde400() {
        assertProblema(mvc.get().uri("/api/prazos/abc").exchange(), HttpStatus.BAD_REQUEST, "dados-invalidos");
    }

    @Test
    void tamanhoDePaginaAcimaDoMaximoResponde400() {
        MvcTestResult resultado = mvc.get().uri("/api/prazos?tamanho=101").exchange();

        assertProblema(resultado, HttpStatus.BAD_REQUEST, "dados-invalidos");
        assertThat(resultado).bodyJson().hasPathSatisfying("$.erros[0].campo",
                valor -> valor.assertThat().isEqualTo("tamanho"));
    }

    private MvcTestResult postarPublicacao(String chave, String corpo) {
        return mvc.post().uri("/api/publicacoes")
                .header("Idempotency-Key", chave)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo)
                .exchange();
    }

    private static String corpo(MvcTestResult resultado) {
        return new String(resultado.getResponse().getContentAsByteArray(), java.nio.charset.StandardCharsets.UTF_8);
    }

    private static String publicacao(String processo, String data, String prazo) {
        return """
                {"numeroProcesso": "%s", "dataDisponibilizacao": "%s", "prazoEmDias": %s}
                """.formatted(processo, data, prazo);
    }

    private static void assertProblema(MvcTestResult resultado, HttpStatus status, String codigo) {
        assertThat(resultado).hasStatus(status);
        assertThat(resultado).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(resultado).bodyJson()
                .hasPathSatisfying("$.type", valor -> valor.assertThat().isEqualTo(PROBLEMA + codigo))
                .hasPathSatisfying("$.status", valor -> valor.assertThat().isEqualTo(status.value()))
                .hasPathSatisfying("$.title", valor -> valor.assertThat().asString().isNotBlank())
                .hasPathSatisfying("$.detail", valor -> valor.assertThat().asString().isNotBlank())
                .hasPathSatisfying("$.instance", valor -> valor.assertThat().asString().startsWith("/api/"));
    }
}
