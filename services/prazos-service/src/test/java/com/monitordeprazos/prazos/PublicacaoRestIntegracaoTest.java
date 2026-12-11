package com.monitordeprazos.prazos;

import static org.assertj.core.api.Assertions.assertThat;

import com.monitordeprazos.prazos.application.port.in.Canal;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoCommand;
import com.monitordeprazos.prazos.domain.model.CalendarioForense;
import com.monitordeprazos.prazos.domain.model.NumeroProcesso;
import com.monitordeprazos.prazos.domain.model.Prazo;
import com.monitordeprazos.prazos.domain.model.Publicacao;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import com.monitordeprazos.prazos.domain.model.TipoSuspensao;
import com.monitordeprazos.prazos.domain.service.CalculadoraDePrazo;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;

/**
 * Publicação pela API REST, do controller ao Postgres.
 */
class PublicacaoRestIntegracaoTest extends TesteDeIntegracao {

    private final RestClient api;
    private final JdbcClient jdbc;

    PublicacaoRestIntegracaoTest(@LocalServerPort int porta, JdbcClient jdbc) {
        this.api = RestClient.builder()
                .baseUrl("http://localhost:" + porta)
                .defaultStatusHandler(status -> true, (requisicao, resposta) -> {
                })
                .build();
        this.jdbc = jdbc;
    }

    @Test
    void postRepetidoComAMesmaChaveGeraUmPrazoUmaChaveEUmaLinhaNaOutbox() {
        String processo = NumerosCnj.novo();
        String chave = UUID.randomUUID().toString();

        ResponseEntity<Map> primeiro = postar(chave, processo, "2026-03-09", 15);
        ResponseEntity<Map> repetido = postar(chave, processo, "2026-03-09", 15);

        assertThat(primeiro.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(repetido.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(repetido.getBody()).isEqualTo(primeiro.getBody());
        String id = (String) primeiro.getBody().get("id");
        assertThat(primeiro.getHeaders().getLocation()).hasToString("/api/prazos/" + id);

        assertThat(contar("select count(*) from prazos where numero_processo = ?", processo)).isEqualTo(1);
        assertThat(jdbc.sql("select canal, hash_conteudo from chaves_idempotencia where chave = ?").param(chave)
                .query().singleRow())
                .containsEntry("canal", "API")
                .containsEntry("hash_conteudo", new RegistrarPublicacaoCommand(Canal.API, chave, processo,
                        LocalDate.parse("2026-03-09"), 15).hashDoConteudo());
        assertThat(contar("select count(*) from outbox where chave_particao = ?", processo)).isEqualTo(1);

        Map<String, Object> outbox = jdbc.sql("""
                select tipo_agregado, id_agregado, tipo_evento, versao_evento, publicado_em, tentativas,
                       payload ->> 'prazoId' as prazo_id, payload ->> 'vencimento' as vencimento
                from outbox where chave_particao = ?
                """).param(processo).query().singleRow();
        assertThat(outbox)
                .containsEntry("tipo_agregado", "Prazo")
                .containsEntry("id_agregado", id)
                .containsEntry("tipo_evento", "PrazoCalculado")
                .containsEntry("versao_evento", 1)
                .containsEntry("publicado_em", null)
                .containsEntry("tentativas", 0)
                .containsEntry("prazo_id", id)
                .containsEntry("vencimento", primeiro.getBody().get("vencimento"));
    }

    @Test
    void postsConcorrentesComAMesmaChaveGeramUmUnicoPrazo() throws Exception {
        String processo = NumerosCnj.novo();
        String chave = UUID.randomUUID().toString();
        int requisicoes = 8;
        var largada = new CountDownLatch(1);
        List<Future<ResponseEntity<Map>>> respostas = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(requisicoes)) {
            for (int i = 0; i < requisicoes; i++) {
                Callable<ResponseEntity<Map>> tarefa = () -> {
                    largada.await();
                    return postar(chave, processo, "2026-03-09", 15);
                };
                respostas.add(executor.submit(tarefa));
            }
            largada.countDown();
        }

        List<ResponseEntity<Map>> resultados = new ArrayList<>();
        for (Future<ResponseEntity<Map>> resposta : respostas) {
            resultados.add(resposta.get());
        }
        assertThat(resultados).extracting(ResponseEntity::getStatusCode)
                .containsOnly(HttpStatus.CREATED, HttpStatus.OK)
                .filteredOn(HttpStatus.CREATED::equals).hasSize(1);
        assertThat(resultados).extracting(r -> r.getBody().get("id")).containsOnly(resultados.getFirst().getBody().get("id"));
        assertThat(contar("select count(*) from prazos where numero_processo = ?", processo)).isEqualTo(1);
        assertThat(contar("select count(*) from chaves_idempotencia where chave = ?", chave)).isEqualTo(1);
        assertThat(contar("select count(*) from outbox where chave_particao = ?", processo)).isEqualTo(1);
    }

    /**
     * Art. 224, § 1º, do CPC e Resolução CNJ 185/2013: dia com prazo suspenso por ato do tribunal não é contado.
     * O teste usa 2031 para a suspensão não alterar os prazos dos outros testes no banco compartilhado.
     */
    @Test
    void prazoCalculadoComSuspensaoCadastradaPelaApiRespeitaASuspensao() {
        LocalDate disponibilizacao = LocalDate.of(2031, 3, 10);
        LocalDate suspenso = disponibilizacao.plusDays(3);
        ResponseEntity<Map> suspensao = api.post().uri("/api/suspensoes").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("inicio", suspenso.toString(), "fim", suspenso.toString(),
                        "tipo", "SUSPENSAO_DE_PRAZO", "motivo", "Portaria de teste"))
                .retrieve().toEntity(Map.class);
        assertThat(suspensao.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String processo = NumerosCnj.novo();

        ResponseEntity<Map> resposta = postar(UUID.randomUUID().toString(), processo, disponibilizacao.toString(), 15);

        var calculadora = new CalculadoraDePrazo();
        var publicacao = new Publicacao(new NumeroProcesso(processo), disponibilizacao, 15);
        Prazo comSuspensao = calculadora.calcular(publicacao,
                new CalendarioForense(List.of(Suspensao.doDia(suspenso, TipoSuspensao.SUSPENSAO_DE_PRAZO, "x"))));
        Prazo semSuspensao = calculadora.calcular(publicacao, CalendarioForense.semSuspensoes());
        assertThat(comSuspensao.vencimento()).isAfter(semSuspensao.vencimento());
        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resposta.getBody()).containsEntry("vencimento", comSuspensao.vencimento().toString());
        assertThat((List<Map<String, Object>>) resposta.getBody().get("diasDesconsiderados"))
                .contains(Map.of("data", suspenso.toString(), "motivo", "SUSPENSAO_DE_PRAZO",
                        "descricao", "Portaria de teste"));
        assertThat(jdbc.sql("select vencimento from prazos where numero_processo = ?").param(processo)
                .query(LocalDate.class).single()).isEqualTo(comSuspensao.vencimento());
    }

    @Test
    void consultaEListagemLeemOPrazoGravado() {
        String processo = NumerosCnj.novo();
        ResponseEntity<Map> criado = postar(UUID.randomUUID().toString(), processo, "2026-04-06", 5);

        ResponseEntity<Map> consulta = api.get().uri(criado.getHeaders().getLocation().toString())
                .retrieve().toEntity(Map.class);
        ResponseEntity<Map> pagina = api.get().uri("/api/prazos?pagina=0&tamanho=100").retrieve().toEntity(Map.class);

        assertThat(consulta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(consulta.getBody()).isEqualTo(criado.getBody());
        List<Map<String, Object>> itens = (List<Map<String, Object>>) pagina.getBody().get("itens");
        assertThat(itens).extracting(item -> (String) item.get("vencimento")).isSorted();
    }

    @Test
    void chaveReutilizadaComOutroConteudoResponde422SemGravarNada() {
        String processo = NumerosCnj.novo();
        String chave = UUID.randomUUID().toString();
        ResponseEntity<Map> primeiro = postar(chave, processo, "2026-03-09", 15);

        ResponseEntity<Map> reuso = postar(chave, processo, "2026-03-10", 15);

        assertThat(primeiro.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(reuso.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(reuso.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(reuso.getBody())
                .containsEntry("type", "urn:monitor-de-prazos:problema:chave-de-idempotencia-reutilizada");
        assertThat(contar("select count(*) from prazos where numero_processo = ?", processo)).isEqualTo(1);
        assertThat(contar("select count(*) from chaves_idempotencia where chave = ?", chave)).isEqualTo(1);
        assertThat(contar("select count(*) from outbox where chave_particao = ?", processo)).isEqualTo(1);
    }

    @Test
    void numeroCnjInvalidoResponde422SemGravarNada() {
        String chave = UUID.randomUUID().toString();

        ResponseEntity<Map> resposta = postar(chave, NumerosCnj.comDigitoInvalido(), "2026-03-09", 15);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(resposta.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(contar("select count(*) from chaves_idempotencia where chave = ?", chave)).isZero();
    }

    private ResponseEntity<Map> postar(String chave, String processo, String data, int prazo) {
        return api.post().uri("/api/publicacoes")
                .header("Idempotency-Key", chave)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("numeroProcesso", processo, "dataDisponibilizacao", data, "prazoEmDias", prazo))
                .retrieve()
                .toEntity(Map.class);
    }

    private long contar(String sql, Object parametro) {
        return jdbc.sql(sql).param(parametro).query(Long.class).single();
    }
}
