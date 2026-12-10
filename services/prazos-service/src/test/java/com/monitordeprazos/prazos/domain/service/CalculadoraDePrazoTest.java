package com.monitordeprazos.prazos.domain.service;

import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.FERIADO_FORENSE;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.FERIADO_NACIONAL;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.FIM_DE_SEMANA;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.RECESSO;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.EXPEDIENTE_ALTERADO;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.SUSPENSAO_DE_PRAZO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import com.monitordeprazos.prazos.domain.model.CalendarioForense;
import com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao;
import com.monitordeprazos.prazos.domain.model.NumeroProcesso;
import com.monitordeprazos.prazos.domain.model.Prazo;
import com.monitordeprazos.prazos.domain.model.Publicacao;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import com.monitordeprazos.prazos.domain.model.TipoSuspensao;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Casos da tabela de docs/REGRAS-DE-PRAZO.md, contados à mão antes da implementação.
 * Qualquer mudança aqui precisa ser feita também no documento.
 */
class CalculadoraDePrazoTest {

    private static final NumeroProcesso PROCESSO = new NumeroProcesso("0001234-03.2026.8.26.0100");

    private final CalculadoraDePrazo calculadora = new CalculadoraDePrazo();

    @ParameterizedTest(name = "{0}")
    @MethodSource("casosDaTabela")
    void calculaOsCasosDaTabela(String caso, LocalDate disponibilizacao, int prazoEmDias, List<Suspensao> suspensoes,
            LocalDate publicacao, LocalDate inicio, LocalDate vencimento, List<Desconsiderado> desconsiderados,
            int totalDesconsiderados) {
        Prazo prazo = calculadora.calcular(
                new Publicacao(PROCESSO, disponibilizacao, prazoEmDias), new CalendarioForense(suspensoes));

        assertThat(prazo.numeroProcesso()).isEqualTo(PROCESSO);
        assertThat(prazo.dataDisponibilizacao()).isEqualTo(disponibilizacao);
        assertThat(prazo.dataPublicacao()).as("publicação").isEqualTo(publicacao);
        assertThat(prazo.inicioContagem()).as("início da contagem").isEqualTo(inicio);
        assertThat(prazo.vencimento()).as("vencimento").isEqualTo(vencimento);
        assertThat(prazo.diasUteis()).isEqualTo(prazoEmDias);
        assertThat(prazo.diasDesconsiderados())
                .as("dias desconsiderados")
                .map(dia -> new Desconsiderado(dia.data(), dia.motivo()))
                .containsExactlyElementsOf(desconsiderados);
        assertThat(desconsiderados).as("conferência da transcrição da tabela").hasSize(totalDesconsiderados);
    }

    static Stream<Arguments> casosDaTabela() {
        return Stream.of(
                caso("C01 Disponibilização numa sexta-feira, Lei 11.419/2006, art. 4º, § 3º",
                        "2026-03-06", 5, List.of(), "2026-03-09", "2026-03-10", "2026-03-16",
                        new Dias().fds("2026-03-07", "2026-03-08", "2026-03-14", "2026-03-15"), 4),
                caso("C02 Prazo de 1 dia com fim de semana antes do início, CPC, art. 224, § 3º",
                        "2026-03-12", 1, List.of(), "2026-03-13", "2026-03-16", "2026-03-16",
                        new Dias().fds("2026-03-14", "2026-03-15"), 2),
                caso("C03 Carnaval entre a disponibilização e a publicação, CPC, art. 216",
                        "2026-02-13", 5, List.of(), "2026-02-18", "2026-02-19", "2026-02-25",
                        new Dias().fds("2026-02-14", "2026-02-15").ff("2026-02-16", "2026-02-17")
                                .fds("2026-02-21", "2026-02-22"), 6),
                caso("C04 Carnaval no meio da contagem, CPC, art. 219",
                        "2027-02-03", 5, List.of(), "2027-02-04", "2027-02-05", "2027-02-15",
                        new Dias().fds("2027-02-06", "2027-02-07").ff("2027-02-08", "2027-02-09")
                                .fds("2027-02-13", "2027-02-14"), 6),
                caso("C05 Sexta-feira Santa entre a publicação e o início, CPC, art. 224, § 3º",
                        "2026-04-01", 5, List.of(), "2026-04-02", "2026-04-06", "2026-04-10",
                        new Dias().ff("2026-04-03").fds("2026-04-04", "2026-04-05"), 3),
                caso("C06 Véspera da Sexta-feira Santa, Lei 11.419/2006, art. 4º, § 3º",
                        "2027-03-25", 5, List.of(), "2027-03-29", "2027-03-30", "2027-04-05",
                        new Dias().ff("2027-03-26").fds("2027-03-27", "2027-03-28", "2027-04-03", "2027-04-04"), 5),
                caso("C07 Véspera de Tiradentes, Lei 11.419/2006, art. 4º, § 3º",
                        "2026-04-20", 5, List.of(), "2026-04-22", "2026-04-23", "2026-04-29",
                        new Dias().fn("2026-04-21").fds("2026-04-25", "2026-04-26"), 3),
                caso("C08 Véspera da Consciência Negra, Lei 14.759/2023",
                        "2026-11-19", 5, List.of(), "2026-11-23", "2026-11-24", "2026-11-30",
                        new Dias().fn("2026-11-20").fds("2026-11-21", "2026-11-22", "2026-11-28", "2026-11-29"), 5),
                caso("C09 Corpus Christi entre a publicação e o início, CPC, art. 224, § 3º",
                        "2026-06-02", 5, List.of(), "2026-06-03", "2026-06-05", "2026-06-11",
                        new Dias().ff("2026-06-04").fds("2026-06-06", "2026-06-07"), 3),
                caso("C10 Prazo de 15 dias com Corpus Christi antes do vencimento, CPC, art. 219",
                        "2026-05-13", 15, List.of(), "2026-05-14", "2026-05-15", "2026-06-05",
                        new Dias().fds("2026-05-16", "2026-05-17", "2026-05-23", "2026-05-24", "2026-05-30",
                                "2026-05-31").ff("2026-06-04"), 7),
                caso("C11 Suspensão de prazo no meio da contagem, portaria do tribunal e CPC, art. 216",
                        "2026-10-19", 10,
                        List.of(new Suspensao(LocalDate.parse("2026-10-23"), LocalDate.parse("2026-10-27"),
                                TipoSuspensao.SUSPENSAO_DE_PRAZO, "Portaria do tribunal")),
                        "2026-10-20", "2026-10-21", "2026-11-09",
                        new Dias().sp("2026-10-23").fds("2026-10-24", "2026-10-25").sp("2026-10-26", "2026-10-27")
                                .fds("2026-10-31", "2026-11-01").fn("2026-11-02").fds("2026-11-07", "2026-11-08"), 10),
                caso("C12 Prazo de 15 dias que atravessa o recesso, CPC, art. 220",
                        "2026-12-14", 15, List.of(), "2026-12-15", "2026-12-16", "2027-02-05",
                        new Dias().fds("2026-12-19", "2026-12-20").r("2026-12-21", "2026-12-24").depoisDoNatal()
                                .fds("2027-01-23", "2027-01-24", "2027-01-30", "2027-01-31"), 37),
                caso("C13 Disponibilização na véspera do recesso, CPC, art. 220",
                        "2026-12-18", 5, List.of(), "2026-12-21", "2027-01-21", "2027-01-27",
                        new Dias().fds("2026-12-19", "2026-12-20").r("2026-12-22", "2026-12-24")
                                .depoisDoNatal().fds("2027-01-23", "2027-01-24"), 34),
                caso("C14 Disponibilização dentro do recesso, CPC, art. 220",
                        "2026-12-22", 5, List.of(), "2026-12-23", "2027-01-21", "2027-01-27",
                        new Dias().r("2026-12-24", "2026-12-24").depoisDoNatal().fds("2027-01-23", "2027-01-24"), 30),
                caso("C15 Disponibilização na véspera do último dia do recesso, CPC, art. 220",
                        "2027-01-19", 1, List.of(), "2027-01-20", "2027-01-21", "2027-01-21",
                        new Dias(), 0),
                caso("C16 Vencimento na quarta-feira de Cinzas, CPC, art. 224, § 1º",
                        "2026-02-10", 3, List.of(), "2026-02-11", "2026-02-12", "2026-02-19",
                        new Dias().fds("2026-02-14", "2026-02-15").ff("2026-02-16", "2026-02-17").ea("2026-02-18"), 5),
                caso("C17 Indisponibilidade no meio do prazo sem efeito, CPC, art. 224, § 1º",
                        "2026-08-17", 5, List.of(indisponibilidade("2026-08-20")),
                        "2026-08-18", "2026-08-19", "2026-08-25",
                        new Dias().fds("2026-08-22", "2026-08-23"), 2),
                caso("C18 Indisponibilidade no dia do vencimento, CPC, art. 224, § 1º, e Resolução CNJ 185/2013",
                        "2026-08-17", 5, List.of(indisponibilidade("2026-08-25")),
                        "2026-08-18", "2026-08-19", "2026-08-26",
                        new Dias().fds("2026-08-22", "2026-08-23").ea("2026-08-25"), 3),
                caso("C19 Indisponibilidade no dia do início, CPC, art. 224, § 1º",
                        "2026-08-17", 5, List.of(indisponibilidade("2026-08-19")),
                        "2026-08-18", "2026-08-20", "2026-08-26",
                        new Dias().ea("2026-08-19").fds("2026-08-22", "2026-08-23"), 3),
                caso("C20 20 de novembro antes da Lei 14.759/2023",
                        "2023-11-17", 5, List.of(), "2023-11-20", "2023-11-21", "2023-11-27",
                        new Dias().fds("2023-11-18", "2023-11-19", "2023-11-25", "2023-11-26"), 4));
    }


    private static Suspensao indisponibilidade(String data) {
        return Suspensao.doDia(LocalDate.parse(data), TipoSuspensao.EXPEDIENTE_ALTERADO, "Indisponibilidade do sistema");
    }

    @Test
    void exigePublicacaoECalendario() {
        var publicacao = new Publicacao(PROCESSO, LocalDate.parse("2026-03-06"), 5);

        assertThatNullPointerException().isThrownBy(() -> calculadora.calcular(null, CalendarioForense.semSuspensoes()));
        assertThatNullPointerException().isThrownBy(() -> calculadora.calcular(publicacao, null));
    }

    private static Arguments caso(String caso, String disponibilizacao, int prazo, List<Suspensao> suspensoes,
            String publicacao, String inicio, String vencimento, Dias desconsiderados, int total) {
        return Arguments.of(caso, LocalDate.parse(disponibilizacao), prazo, suspensoes, LocalDate.parse(publicacao),
                LocalDate.parse(inicio), LocalDate.parse(vencimento), desconsiderados.lista, total);
    }

    record Desconsiderado(LocalDate data, MotivoDesconsideracao motivo) {
    }

    /**
     * Monta a lista esperada de dias desconsiderados em ordem cronológica.
     */
    private static final class Dias {

        private final List<Desconsiderado> lista = new ArrayList<>();

        Dias fds(String... datas) {
            return adiciona(FIM_DE_SEMANA, datas);
        }

        Dias fn(String... datas) {
            return adiciona(FERIADO_NACIONAL, datas);
        }

        Dias ff(String... datas) {
            return adiciona(FERIADO_FORENSE, datas);
        }

        Dias sp(String... datas) {
            return adiciona(SUSPENSAO_DE_PRAZO, datas);
        }

        Dias ea(String... datas) {
            return adiciona(EXPEDIENTE_ALTERADO, datas);
        }

        /**
         * Dias úteis de recesso de {@code de} a {@code ate}, inclusive.
         */
        Dias r(String de, String ate) {
            LocalDate.parse(de).datesUntil(LocalDate.parse(ate).plusDays(1))
                    .forEach(data -> lista.add(new Desconsiderado(data, RECESSO)));
            return this;
        }

        /**
         * Dias de 25/12/2026 a 20/01/2027 com o motivo de cada um, comuns aos casos C12, C13 e C14.
         */
        Dias depoisDoNatal() {
            return fn("2026-12-25").fds("2026-12-26", "2026-12-27")
                    .r("2026-12-28", "2026-12-31").fn("2027-01-01").fds("2027-01-02", "2027-01-03")
                    .r("2027-01-04", "2027-01-08").fds("2027-01-09", "2027-01-10")
                    .r("2027-01-11", "2027-01-15").fds("2027-01-16", "2027-01-17")
                    .r("2027-01-18", "2027-01-20");
        }

        private Dias adiciona(MotivoDesconsideracao motivo, String... datas) {
            for (String data : datas) {
                lista.add(new Desconsiderado(LocalDate.parse(data), motivo));
            }
            return this;
        }
    }
}
