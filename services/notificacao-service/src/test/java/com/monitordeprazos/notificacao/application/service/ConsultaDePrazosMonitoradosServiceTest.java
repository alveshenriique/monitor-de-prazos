package com.monitordeprazos.notificacao.application.service;

import static com.monitordeprazos.notificacao.application.service.RegistrarPrazoCalculadoServiceTest.prazoComVencimento;
import static org.assertj.core.api.Assertions.assertThat;

import com.monitordeprazos.notificacao.application.port.PaginaSolicitada;
import com.monitordeprazos.notificacao.application.port.PrazoComUrgencia;
import com.monitordeprazos.notificacao.application.port.in.FiltroDePrazos;
import com.monitordeprazos.notificacao.domain.model.PrazoMonitorado;
import com.monitordeprazos.notificacao.domain.model.Urgencia;
import com.monitordeprazos.notificacao.domain.service.CalculadoraDeUrgencia;
import com.monitordeprazos.notificacao.fake.PrazoMonitoradoRepositoryEmMemoria;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConsultaDePrazosMonitoradosServiceTest {

    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 10);
    private static final Clock RELOGIO = Clock.fixed(HOJE.atTime(9, 0).atZone(SAO_PAULO).toInstant(), SAO_PAULO);

    private final PrazoMonitoradoRepositoryEmMemoria repository = new PrazoMonitoradoRepositoryEmMemoria();
    private final ConsultaDePrazosMonitoradosService service =
            new ConsultaDePrazosMonitoradosService(repository, new CalculadoraDeUrgencia(RELOGIO));

    @BeforeEach
    void umPrazoPorDia() {
        for (int dias = -3; dias <= 9; dias++) {
            PrazoMonitorado prazo = prazoComVencimento(HOJE.plusDays(dias));
            repository.salvar(prazo, UUID.randomUUID(), Instant.now(RELOGIO));
        }
    }

    @Test
    void listaEmOrdemDeVencimentoComAUrgenciaDeHoje() {
        var pagina = service.listar(FiltroDePrazos.nenhum(), new PaginaSolicitada(0, 100));

        assertThat(pagina.totalItens()).isEqualTo(13);
        assertThat(pagina.itens()).extracting(item -> item.prazo().vencimento()).isSorted();
        assertThat(pagina.itens()).first().satisfies(item -> {
            assertThat(item.urgencia()).isEqualTo(Urgencia.VENCIDO);
            assertThat(item.diasCorridosAteVencimento()).isEqualTo(-3);
        });
        assertThat(pagina.itens()).last().satisfies(item -> {
            assertThat(item.urgencia()).isEqualTo(Urgencia.NORMAL);
            assertThat(item.diasCorridosAteVencimento()).isEqualTo(9);
        });
    }

    @ParameterizedTest(name = "{0}: {1} prazos")
    @CsvSource({"VENCIDO, 3", "VENCE_HOJE, 1", "CRITICO, 2", "ATENCAO, 3", "NORMAL, 4"})
    void filtraPelaUrgenciaDeHoje(Urgencia urgencia, int quantidade) {
        var pagina = service.listar(FiltroDePrazos.porUrgencia(urgencia), new PaginaSolicitada(0, 100));

        assertThat(pagina.totalItens()).isEqualTo(quantidade);
        assertThat(pagina.itens()).extracting(PrazoComUrgencia::urgencia).containsOnly(urgencia);
    }

    @Test
    void paginaOResultadoFiltrado() {
        var primeira = service.listar(FiltroDePrazos.porUrgencia(Urgencia.NORMAL), new PaginaSolicitada(0, 3));
        var segunda = service.listar(FiltroDePrazos.porUrgencia(Urgencia.NORMAL), new PaginaSolicitada(1, 3));

        assertThat(primeira.itens()).hasSize(3);
        assertThat(segunda.itens()).hasSize(1);
        assertThat(primeira.totalPaginas()).isEqualTo(2);
        assertThat(segunda.itens().getFirst().prazo().vencimento()).isEqualTo(HOJE.plusDays(9));
    }

    @ParameterizedTest(name = "busca \"{0}\": {1} prazos")
    @CsvSource({
            "4321, 2",
            "7654321-10.2026, 1",
            "765432110, 1",
            "9999999, 0"
    })
    void buscaPorTrechoDoNumeroComOuSemMascara(String trecho, int quantidade) {
        repository.salvar(comNumero("7654321-10.2026.8.26.0100"), UUID.randomUUID(), Instant.now(RELOGIO));
        repository.salvar(comNumero("0004321-55.2025.8.26.0001"), UUID.randomUUID(), Instant.now(RELOGIO));

        var filtro = new FiltroDePrazos(Optional.empty(), Optional.of(trecho));

        var pagina = service.listar(filtro, new PaginaSolicitada(0, 100));

        assertThat(pagina.totalItens()).isEqualTo(quantidade);
    }

    private static PrazoMonitorado comNumero(String numero) {
        return new PrazoMonitorado(UUID.randomUUID(), numero, HOJE, HOJE.plusDays(1), HOJE.plusDays(20), 13,
                List.of());
    }
}
