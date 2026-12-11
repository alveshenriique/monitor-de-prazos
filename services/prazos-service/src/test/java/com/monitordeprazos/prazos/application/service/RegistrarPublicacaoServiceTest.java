package com.monitordeprazos.prazos.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.monitordeprazos.prazos.application.port.PrazoRegistrado;
import com.monitordeprazos.prazos.application.port.SuspensaoCadastrada;
import com.monitordeprazos.prazos.application.port.in.Canal;
import com.monitordeprazos.prazos.application.port.in.RegistrarPublicacaoCommand;
import com.monitordeprazos.prazos.application.port.in.ResultadoDoRegistro;
import com.monitordeprazos.prazos.application.port.out.ChaveRegistrada;
import com.monitordeprazos.prazos.application.port.out.PrazoCalculado;
import com.monitordeprazos.prazos.domain.model.CalendarioForense;
import com.monitordeprazos.prazos.domain.model.DiaDesconsiderado;
import com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao;
import com.monitordeprazos.prazos.domain.model.NumeroProcesso;
import com.monitordeprazos.prazos.domain.model.NumeroProcessoInvalidoException;
import com.monitordeprazos.prazos.domain.model.Prazo;
import com.monitordeprazos.prazos.domain.model.Publicacao;
import com.monitordeprazos.prazos.domain.model.PublicacaoInvalidaException;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class RegistrarPublicacaoServiceTest {

    private static final String PROCESSO = "0001234-03.2026.8.26.0100";
    private static final LocalDate SEGUNDA = LocalDate.of(2026, 3, 9);
    private static final Instant AGORA = Instant.parse("2026-03-09T12:34:56.789123Z");

    private final PrazoRepositoryEmMemoria prazos = new PrazoRepositoryEmMemoria();
    private final SuspensaoRepositoryEmMemoria suspensoes = new SuspensaoRepositoryEmMemoria();
    private final RegistroDeChavesEmMemoria chaves = new RegistroDeChavesEmMemoria();
    private final RegistroDeEventosEmMemoria eventos = new RegistroDeEventosEmMemoria();
    private final CalculadoraDePrazo calculadora = new CalculadoraDePrazo();

    private final RegistrarPublicacaoService service = new RegistrarPublicacaoService(
            calculadora, prazos, suspensoes, chaves, eventos, Clock.fixed(AGORA, ZoneOffset.UTC));

    @Test
    void primeiraChamadaCalculaSalvaOPrazoERegistraAChave() {
        ResultadoDoRegistro resultado = service.registrar(comando("chave-1", SEGUNDA, 15));

        assertThat(resultado).isInstanceOf(ResultadoDoRegistro.Novo.class);
        PrazoRegistrado registrado = resultado.prazo();
        assertThat(registrado.prazo()).isEqualTo(calcularSemSuspensoes(SEGUNDA, 15));
        assertThat(registrado.registradoEm()).isEqualTo(Instant.parse("2026-03-09T12:34:56.789Z"));
        assertThat(prazos.todos()).containsExactly(registrado);
        assertThat(chaves.todas()).containsExactlyEntriesOf(Map.of(
                new RegistroDeChavesEmMemoria.Chave(Canal.API, "chave-1"),
                new ChaveRegistrada(registrado.id(), comando("chave-1", SEGUNDA, 15).hashDoConteudo())));
    }

    @ParameterizedTest(name = "canal {0}")
    @EnumSource(Canal.class)
    void chaveRepetidaComOMesmoConteudoDevolveOPrazoExistenteSemRecalcular(Canal canal) {
        PrazoRegistrado primeiro = service.registrar(comando(canal, "chave-1", PROCESSO, SEGUNDA, 15)).prazo();
        int buscasDaPrimeiraChamada = suspensoes.buscas().size();
        suspensoes.salvar(cadastrada(Suspensao.doDia(
                SEGUNDA.plusDays(3), TipoSuspensao.SUSPENSAO_DE_PRAZO, "Portaria cadastrada depois")));

        ResultadoDoRegistro repetido = service.registrar(comando(canal, "chave-1", PROCESSO, SEGUNDA, 15));

        assertThat(repetido).isEqualTo(new ResultadoDoRegistro.Repetido(primeiro));
        assertThat(suspensoes.buscas()).as("nenhuma busca de suspensões").hasSize(buscasDaPrimeiraChamada);
        assertThat(prazos.todos()).hasSize(1);
        assertThat(chaves.todas()).hasSize(1);
        assertThat(eventos.todos()).hasSize(1);
    }

    @ParameterizedTest(name = "canal {0}, {1}")
    @MethodSource("conteudosDiferentes")
    void chaveRepetidaComOutroConteudoIndicaReusoSemGravarNada(
            Canal canal, String diferenca, RegistrarPublicacaoCommand outroConteudo) {
        PrazoRegistrado primeiro = service.registrar(comando(canal, "chave-1", PROCESSO, SEGUNDA, 15)).prazo();
        int buscasDaPrimeiraChamada = suspensoes.buscas().size();

        ResultadoDoRegistro resultado = service.registrar(new RegistrarPublicacaoCommand(canal, "chave-1",
                outroConteudo.numeroProcesso(), outroConteudo.dataDisponibilizacao(), outroConteudo.prazoEmDias()));

        assertThat(resultado).isEqualTo(new ResultadoDoRegistro.ChaveReutilizada(primeiro));
        assertThat(suspensoes.buscas()).as("nenhuma busca de suspensões").hasSize(buscasDaPrimeiraChamada);
        assertThat(prazos.todos()).containsExactly(primeiro);
        assertThat(chaves.todas()).hasSize(1);
        assertThat(eventos.todos()).hasSize(1);
    }

    static Stream<Arguments> conteudosDiferentes() {
        return Stream.of(Canal.values()).flatMap(canal -> Stream.of(
                Arguments.of(canal, "outro processo", comando(canal, "x", "0001234-30.2026.8.26.0100", SEGUNDA, 15)),
                Arguments.of(canal, "outra data", comando(canal, "x", PROCESSO, SEGUNDA.plusDays(1), 15)),
                Arguments.of(canal, "outro prazo", comando(canal, "x", PROCESSO, SEGUNDA, 5))));
    }

    @Test
    void mesmaChaveEmCanaisDiferentesGeraPrazosDiferentes() {
        PrazoRegistrado pelaApi = service.registrar(comando(Canal.API, "chave-1", PROCESSO, SEGUNDA, 15)).prazo();

        ResultadoDoRegistro peloKafka = service.registrar(comando(Canal.KAFKA, "chave-1", PROCESSO, SEGUNDA, 15));

        assertThat(peloKafka).isInstanceOf(ResultadoDoRegistro.Novo.class);
        assertThat(peloKafka.prazo().id()).isNotEqualTo(pelaApi.id());
        assertThat(chaves.todas()).containsOnlyKeys(
                new RegistroDeChavesEmMemoria.Chave(Canal.API, "chave-1"),
                new RegistroDeChavesEmMemoria.Chave(Canal.KAFKA, "chave-1"));
        assertThat(prazos.todos()).hasSize(2);
    }

    @Test
    void chavesDiferentesGeramPrazosDiferentes() {
        PrazoRegistrado primeiro = service.registrar(comando("chave-1", SEGUNDA, 15)).prazo();
        PrazoRegistrado segundo = service.registrar(comando("chave-2", SEGUNDA, 15)).prazo();

        assertThat(segundo.id()).isNotEqualTo(primeiro.id());
        assertThat(prazos.todos()).hasSize(2);
        assertThat(eventos.todos()).hasSize(2);
    }

    @Test
    void aplicaAsSuspensoesCadastradas() {
        var suspensao = new Suspensao(
                SEGUNDA.plusDays(2), SEGUNDA.plusDays(3), TipoSuspensao.SUSPENSAO_DE_PRAZO, "Portaria 12/2026");
        suspensoes.salvar(cadastrada(suspensao));

        Prazo prazo = service.registrar(comando("chave-1", SEGUNDA, 15)).prazo().prazo();

        Prazo semSuspensao = calcularSemSuspensoes(SEGUNDA, 15);
        assertThat(prazo.vencimento()).isEqualTo(semSuspensao.vencimento().plusDays(2));
        assertThat(prazo.diasDesconsiderados()).contains(
                new DiaDesconsiderado(SEGUNDA.plusDays(2), MotivoDesconsideracao.SUSPENSAO_DE_PRAZO, "Portaria 12/2026"),
                new DiaDesconsiderado(SEGUNDA.plusDays(3), MotivoDesconsideracao.SUSPENSAO_DE_PRAZO, "Portaria 12/2026"));
    }

    @Test
    void ignoraSuspensoesForaDoPeriodoDoPrazo() {
        suspensoes.salvar(cadastrada(Suspensao.doDia(
                SEGUNDA.minusDays(1), TipoSuspensao.SUSPENSAO_DE_PRAZO, "Antes da disponibilização")));

        Prazo prazo = service.registrar(comando("chave-1", SEGUNDA, 15)).prazo().prazo();

        assertThat(prazo).isEqualTo(calcularSemSuspensoes(SEGUNDA, 15));
    }

    @Test
    void ampliaAJanelaQuandoOVencimentoPassaDoFimDaPrimeiraBusca() {
        int prazoEmDias = 30;
        LocalDate fimDaPrimeiraJanela = SEGUNDA.plusDays(prazoEmDias * 2L + RegistrarPublicacaoService.FOLGA_DA_JANELA_EM_DIAS);
        var longa = new Suspensao(
                SEGUNDA.plusDays(10), SEGUNDA.plusDays(100), TipoSuspensao.SUSPENSAO_DE_PRAZO, "Calamidade");
        LocalDate depoisDaJanela = fimDaPrimeiraJanela.plusDays(7);
        var posterior = Suspensao.doDia(depoisDaJanela, TipoSuspensao.SUSPENSAO_DE_PRAZO, "Portaria posterior");
        suspensoes.salvar(cadastrada(longa));
        suspensoes.salvar(cadastrada(posterior));

        Prazo prazo = service.registrar(comando("chave-1", SEGUNDA, prazoEmDias)).prazo().prazo();

        Prazo esperado = calculadora.calcular(
                new Publicacao(new NumeroProcesso(PROCESSO), SEGUNDA, prazoEmDias),
                new CalendarioForense(List.of(longa, posterior)));
        assertThat(prazo).isEqualTo(esperado);
        assertThat(prazo.vencimento()).isAfter(depoisDaJanela);
        assertThat(prazo.diasDesconsiderados()).contains(
                new DiaDesconsiderado(depoisDaJanela, MotivoDesconsideracao.SUSPENSAO_DE_PRAZO, "Portaria posterior"));
        assertThat(suspensoes.buscas()).hasSizeGreaterThan(1);
        assertThat(suspensoes.buscas().getFirst())
                .isEqualTo(new SuspensaoRepositoryEmMemoria.Busca(SEGUNDA, fimDaPrimeiraJanela));
    }

    @Test
    void registraOEventoPrazoCalculado() {
        suspensoes.salvar(cadastrada(Suspensao.doDia(
                SEGUNDA.plusDays(2), TipoSuspensao.EXPEDIENTE_ALTERADO, "Queda do sistema")));

        PrazoRegistrado registrado = service.registrar(comando("chave-1", SEGUNDA, 15)).prazo();

        assertThat(eventos.todos()).singleElement().isInstanceOfSatisfying(PrazoCalculado.class, evento -> {
            assertThat(evento.eventType()).isEqualTo("PrazoCalculado");
            assertThat(evento.eventVersion()).isEqualTo(1);
            assertThat(evento.occurredAt()).isEqualTo(registrado.registradoEm());
            assertThat(evento.tipoAgregado()).isEqualTo("Prazo");
            assertThat(evento.idAgregado()).isEqualTo(registrado.id().toString());
            assertThat(evento.chaveParticao()).isEqualTo(PROCESSO);
            Prazo prazo = registrado.prazo();
            assertThat(evento.payload()).isEqualTo(new PrazoCalculado.Payload(
                    registrado.id(),
                    PROCESSO,
                    prazo.dataDisponibilizacao(),
                    prazo.dataPublicacao(),
                    prazo.inicioContagem(),
                    prazo.vencimento(),
                    15,
                    prazo.diasDesconsiderados().stream()
                            .map(d -> new PrazoCalculado.DiaDesconsiderado(d.data(), d.motivo().name(), d.descricao()))
                            .toList()));
            assertThat(evento.payload().diasDesconsiderados())
                    .contains(new PrazoCalculado.DiaDesconsiderado(
                            SEGUNDA.plusDays(2), "EXPEDIENTE_ALTERADO", "Queda do sistema"));
        });
    }

    @Test
    void requisicaoQuePerdeAReservaDevolveOPrazoDaVencedora() {
        var vencedor = new PrazoRegistrado(UUID.randomUUID(), AGORA, calcularSemSuspensoes(SEGUNDA, 15));
        chaves.antesDaProximaReserva(() -> {
            prazos.salvar(vencedor);
            chaves.reservar(Canal.API, "chave-1", comando("chave-1", SEGUNDA, 15).hashDoConteudo(), vencedor.id());
        });

        ResultadoDoRegistro resultado = service.registrar(comando("chave-1", SEGUNDA, 15));

        assertThat(resultado).isEqualTo(new ResultadoDoRegistro.Repetido(vencedor));
        assertThat(prazos.todos()).containsExactly(vencedor);
        assertThat(eventos.todos()).isEmpty();
    }

    @Test
    void requisicaoQuePerdeAReservaParaOutroConteudoIndicaReuso() {
        var vencedor = new PrazoRegistrado(UUID.randomUUID(), AGORA, calcularSemSuspensoes(SEGUNDA, 5));
        chaves.antesDaProximaReserva(() -> {
            prazos.salvar(vencedor);
            chaves.reservar(Canal.API, "chave-1", comando("chave-1", SEGUNDA, 5).hashDoConteudo(), vencedor.id());
        });

        ResultadoDoRegistro resultado = service.registrar(comando("chave-1", SEGUNDA, 15));

        assertThat(resultado).isEqualTo(new ResultadoDoRegistro.ChaveReutilizada(vencedor));
        assertThat(prazos.todos()).containsExactly(vencedor);
        assertThat(eventos.todos()).isEmpty();
    }

    @Test
    void hashEOSha256DoConteudoCanonico() {
        RegistrarPublicacaoCommand comando = comando("qualquer", SEGUNDA, 15);

        assertThat(comando.conteudoCanonico()).isEqualTo("0001234-03.2026.8.26.0100|2026-03-09|15");
        assertThat(comando.hashDoConteudo())
                .isEqualTo("c2c6490973a12498755cbf3f694850ac9f4082114c7a1301ac7303e2b2f4437f");
        assertThat(comando("outra-chave", SEGUNDA, 15).hashDoConteudo())
                .as("a chave não entra no hash").isEqualTo(comando.hashDoConteudo());
    }

    @Test
    void numeroDeProcessoInvalidoNaoGravaNada() {
        assertThatThrownBy(() -> service.registrar(comando("chave-1", "0001234-99.2026.8.26.0100", SEGUNDA, 15)))
                .isInstanceOf(NumeroProcessoInvalidoException.class);

        assertNadaGravado();
    }

    @Test
    void prazoZeroNaoGravaNada() {
        assertThatThrownBy(() -> service.registrar(comando("chave-1", SEGUNDA, 0)))
                .isInstanceOf(PublicacaoInvalidaException.class);

        assertNadaGravado();
    }

    private void assertNadaGravado() {
        assertThat(prazos.todos()).isEmpty();
        assertThat(chaves.todas()).isEmpty();
        assertThat(eventos.todos()).isEmpty();
    }

    private Prazo calcularSemSuspensoes(LocalDate disponibilizacao, int prazoEmDias) {
        return calculadora.calcular(
                new Publicacao(new NumeroProcesso(PROCESSO), disponibilizacao, prazoEmDias),
                CalendarioForense.semSuspensoes());
    }

    private static RegistrarPublicacaoCommand comando(String chave, LocalDate disponibilizacao, int prazoEmDias) {
        return comando(chave, PROCESSO, disponibilizacao, prazoEmDias);
    }

    private static RegistrarPublicacaoCommand comando(
            String chave, String processo, LocalDate disponibilizacao, int prazoEmDias) {
        return comando(Canal.API, chave, processo, disponibilizacao, prazoEmDias);
    }

    private static RegistrarPublicacaoCommand comando(
            Canal canal, String chave, String processo, LocalDate disponibilizacao, int prazoEmDias) {
        return new RegistrarPublicacaoCommand(canal, chave, processo, disponibilizacao, prazoEmDias);
    }

    private static SuspensaoCadastrada cadastrada(Suspensao suspensao) {
        return new SuspensaoCadastrada(UUID.randomUUID(), AGORA, suspensao);
    }
}
