package com.monitordeprazos.prazos.domain.service;

import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.EXPEDIENTE_ALTERADO;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.RECESSO;
import static com.monitordeprazos.prazos.domain.model.TipoSuspensao.SUSPENSAO_DE_PRAZO;

import com.monitordeprazos.prazos.domain.model.CalendarioForense;
import com.monitordeprazos.prazos.domain.model.DiaDesconsiderado;
import com.monitordeprazos.prazos.domain.model.NumeroProcesso;
import com.monitordeprazos.prazos.domain.model.Prazo;
import com.monitordeprazos.prazos.domain.model.Publicacao;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import com.monitordeprazos.prazos.domain.model.TipoSuspensao;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Percorre todas as datas de disponibilização de 2026 e 2027 e confere propriedades que todo prazo deve ter,
 * qualquer que seja a data.
 */
class CalculadoraDePrazoInvariantesTest {

    private static final NumeroProcesso PROCESSO = new NumeroProcesso("0001234-03.2026.8.26.0100");
    private static final LocalDate PRIMEIRA_DATA = LocalDate.of(2026, 1, 1);
    private static final LocalDate DIA_SEGUINTE_A_ULTIMA_DATA = LocalDate.of(2028, 1, 1);

    private static final CalendarioForense COM_SUSPENSOES = new CalendarioForense(List.of(
            new Suspensao(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 13), SUSPENSAO_DE_PRAZO, "Portaria"),
            Suspensao.doDia(LocalDate.of(2026, 7, 9), SUSPENSAO_DE_PRAZO, "Feriado estadual"),
            new Suspensao(LocalDate.of(2026, 12, 18), LocalDate.of(2027, 1, 22), SUSPENSAO_DE_PRAZO,
                    "Suspensão que cobre o recesso"),
            new Suspensao(LocalDate.of(2027, 10, 25), LocalDate.of(2027, 10, 29), SUSPENSAO_DE_PRAZO, "Correição"),
            Suspensao.doDia(LocalDate.of(2026, 6, 10), TipoSuspensao.EXPEDIENTE_ALTERADO, "Indisponibilidade"),
            new Suspensao(LocalDate.of(2026, 9, 14), LocalDate.of(2026, 9, 16), TipoSuspensao.EXPEDIENTE_ALTERADO,
                    "Indisponibilidade prolongada"),
            new Suspensao(LocalDate.of(2027, 4, 5), LocalDate.of(2027, 4, 6), TipoSuspensao.EXPEDIENTE_ALTERADO,
                    "Expediente reduzido")));

    private final CalculadoraDePrazo calculadora = new CalculadoraDePrazo();

    static Stream<Arguments> combinacoes() {
        return Stream.of(1, 5, 15).flatMap(prazo -> Stream.of(
                Arguments.of(prazo, "sem suspensões", CalendarioForense.semSuspensoes()),
                Arguments.of(prazo, "com suspensões", COM_SUSPENSOES)));
    }

    @ParameterizedTest(name = "CPC, arts. 219, 220 e 224, e Lei 11.419/2006, art. 4º: prazo de {0} dias, {1}")
    @MethodSource("combinacoes")
    void todoPrazoRespeitaAsRegrasDeContagem(int prazoEmDias, String descricao, CalendarioForense calendario) {
        var softly = new SoftAssertions();

        PRIMEIRA_DATA.datesUntil(DIA_SEGUINTE_A_ULTIMA_DATA).forEach(disponibilizacao -> {
            Prazo prazo = calculadora.calcular(new Publicacao(PROCESSO, disponibilizacao, prazoEmDias), calendario);
            String contexto = "disponibilização em " + disponibilizacao;
            Set<LocalDate> desconsiderados = prazo.diasDesconsiderados().stream()
                    .map(DiaDesconsiderado::data)
                    .collect(Collectors.toSet());

            softly.assertThat(calendario.isDiaUtil(prazo.vencimento()))
                    .as("CPC, art. 224, § 1º: vencimento em dia útil pleno, %s", contexto).isTrue();
            softly.assertThat(prazo.inicioContagem())
                    .as("CPC, art. 224, § 3º: início depois da publicação, %s", contexto)
                    .isAfter(prazo.dataPublicacao());
            softly.assertThat(calendario.isDiaUtil(prazo.inicioContagem()))
                    .as("CPC, arts. 220 e 224, § 3º: início em dia útil pleno, fora do recesso, %s", contexto)
                    .isTrue();
            softly.assertThat(diasContadosEntre(prazo.inicioContagem(), prazo.vencimento(), desconsiderados,
                            calendario))
                    .as("CPC, art. 219: dias contados do início ao vencimento, %s", contexto).isEqualTo(prazoEmDias);

            softly.assertThat(prazo.dataPublicacao())
                    .as("Lei 11.419/2006, art. 4º, § 3º: publicação depois da disponibilização, %s", contexto)
                    .isAfter(disponibilizacao);
            softly.assertThat(calendario.permitePublicacao(prazo.dataPublicacao()))
                    .as("Lei 11.419/2006, art. 4º, § 3º: publicação em dia com expediente, %s", contexto).isTrue();
            softly.assertThat(disponibilizacao.plusDays(1).datesUntil(prazo.dataPublicacao())
                            .filter(calendario::permitePublicacao).toList())
                    .as("Lei 11.419/2006, art. 4º, § 3º: publicação no primeiro dia com expediente, %s", contexto)
                    .isEmpty();

            softly.assertThat(1 + prazoEmDias + prazo.diasDesconsiderados().size())
                    .as("cada dia até o vencimento é publicação, dia contado ou desconsiderado, %s", contexto)
                    .isEqualTo(ChronoUnit.DAYS.between(disponibilizacao, prazo.vencimento()));
            softly.assertThat(prazo.diasDesconsiderados())
                    .as("dias desconsiderados em ordem, sem dia útil e sem a publicação, %s", contexto)
                    .isSortedAccordingTo((a, b) -> a.data().compareTo(b.data()))
                    .allSatisfy(dia -> {
                        softly.assertThat(dia.data()).isAfter(disponibilizacao).isBeforeOrEqualTo(prazo.vencimento())
                                .isNotEqualTo(prazo.dataPublicacao());
                        softly.assertThat(calendario.isDiaUtil(dia.data())).isFalse();
                    });
            softly.assertThat(prazo.diasDesconsiderados())
                    .as("CPC, art. 224, § 1º: expediente alterado só é desconsiderado no início ou no vencimento, %s",
                            contexto)
                    .filteredOn(dia -> dia.motivo() == EXPEDIENTE_ALTERADO)
                    .allSatisfy(dia -> softly.assertThat(
                                    dia.data().isBefore(prazo.inicioContagem())
                                            || nenhumDiaContadoEntre(dia.data(), prazo.vencimento(), desconsiderados,
                                                    calendario))
                            .as("expediente alterado em %s fora das pontas do prazo", dia.data()).isTrue());
            softly.assertThat(prazo.diasDesconsiderados())
                    .as("CPC, art. 220: o recesso nunca desloca a publicação, %s", contexto)
                    .filteredOn(dia -> dia.motivo() == RECESSO)
                    .allSatisfy(dia -> softly.assertThat(dia.data()).isAfter(prazo.dataPublicacao()));
        });

        softly.assertAll();
    }

    private static boolean nenhumDiaContadoEntre(LocalDate depoisDe, LocalDate antesDe, Set<LocalDate> desconsiderados,
            CalendarioForense calendario) {
        return depoisDe.plusDays(1).datesUntil(antesDe)
                .noneMatch(data -> calendario.contaNoPrazo(data) && !desconsiderados.contains(data));
    }

    /**
     * Dias que contam no prazo entre o início e o vencimento, sem os que foram desconsiderados.
     */
    private static long diasContadosEntre(LocalDate inicio, LocalDate vencimento, Set<LocalDate> desconsiderados,
            CalendarioForense calendario) {
        return inicio.datesUntil(vencimento.plusDays(1))
                .filter(calendario::contaNoPrazo)
                .filter(data -> !desconsiderados.contains(data))
                .count();
    }
}
