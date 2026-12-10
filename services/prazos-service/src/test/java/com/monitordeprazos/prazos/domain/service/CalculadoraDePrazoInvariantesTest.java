package com.monitordeprazos.prazos.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.monitordeprazos.prazos.domain.model.CalendarioForense;
import com.monitordeprazos.prazos.domain.model.DiaDesconsiderado;
import com.monitordeprazos.prazos.domain.model.NumeroProcesso;
import com.monitordeprazos.prazos.domain.model.Prazo;
import com.monitordeprazos.prazos.domain.model.Publicacao;
import com.monitordeprazos.prazos.domain.model.Suspensao;
import java.time.LocalDate;
import java.util.List;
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
            new Suspensao(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 13), "Indisponibilidade prolongada"),
            Suspensao.doDia(LocalDate.of(2026, 7, 9), "Feriado estadual"),
            new Suspensao(LocalDate.of(2026, 12, 18), LocalDate.of(2027, 1, 22), "Suspensão que cobre o recesso"),
            new Suspensao(LocalDate.of(2027, 10, 25), LocalDate.of(2027, 10, 29), "Correição")));

    private final CalculadoraDePrazo calculadora = new CalculadoraDePrazo();

    static Stream<Arguments> combinacoes() {
        return Stream.of(1, 5, 15).flatMap(prazo -> Stream.of(
                Arguments.of(prazo, "sem suspensões", CalendarioForense.semSuspensoes()),
                Arguments.of(prazo, "com suspensões", COM_SUSPENSOES)));
    }

    @ParameterizedTest(name = "CPC, arts. 219 e 224, e Lei 11.419/2006, art. 4º: prazo de {0} dias, {1}")
    @MethodSource("combinacoes")
    void todoPrazoRespeitaAsRegrasDeContagem(int prazoEmDias, String descricao, CalendarioForense calendario) {
        var softly = new SoftAssertions();

        PRIMEIRA_DATA.datesUntil(DIA_SEGUINTE_A_ULTIMA_DATA).forEach(disponibilizacao -> {
            Prazo prazo = calculadora.calcular(new Publicacao(PROCESSO, disponibilizacao, prazoEmDias), calendario);
            String contexto = "disponibilização em " + disponibilizacao;

            softly.assertThat(calendario.isDiaUtil(prazo.vencimento()))
                    .as("CPC, art. 224, § 1º: vencimento em dia útil, %s", contexto).isTrue();
            softly.assertThat(prazo.inicioContagem())
                    .as("CPC, art. 224, § 3º: início depois da publicação, %s", contexto)
                    .isAfter(prazo.dataPublicacao());
            softly.assertThat(diasUteisEntre(prazo.inicioContagem(), prazo.vencimento(), calendario))
                    .as("CPC, art. 219: dias úteis do início ao vencimento, %s", contexto).isEqualTo(prazoEmDias);

            softly.assertThat(prazo.dataPublicacao())
                    .as("Lei 11.419/2006, art. 4º, § 3º: publicação depois da disponibilização, %s", contexto)
                    .isAfter(disponibilizacao);
            softly.assertThat(calendario.isDiaUtil(prazo.dataPublicacao()))
                    .as("Lei 11.419/2006, art. 4º, § 3º: publicação em dia útil, %s", contexto).isTrue();
            softly.assertThat(calendario.isDiaUtil(prazo.inicioContagem()))
                    .as("CPC, art. 224, § 3º: início em dia útil, %s", contexto).isTrue();
            softly.assertThat(prazo.diasDesconsiderados())
                    .as("dias desconsiderados são todos os dias sem contagem até o vencimento, %s", contexto)
                    .containsExactlyElementsOf(diasSemContagemEntre(disponibilizacao, prazo.vencimento(), calendario));
        });

        softly.assertAll();
    }

    private static long diasUteisEntre(LocalDate inicio, LocalDate fim, CalendarioForense calendario) {
        return inicio.datesUntil(fim.plusDays(1)).filter(calendario::isDiaUtil).count();
    }

    private static List<DiaDesconsiderado> diasSemContagemEntre(
            LocalDate disponibilizacao, LocalDate vencimento, CalendarioForense calendario) {
        return disponibilizacao.plusDays(1).datesUntil(vencimento.plusDays(1))
                .filter(data -> !calendario.isDiaUtil(data))
                .map(data -> (DiaDesconsiderado) calendario.situacao(data))
                .toList();
    }
}
