package com.monitordeprazos.prazos.domain.model;

import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.FERIADO_FORENSE;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.FERIADO_NACIONAL;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.FIM_DE_SEMANA;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.RECESSO;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.SUSPENSAO;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class CalendarioForenseTest {

    private static final CalendarioForense SEM_SUSPENSOES = CalendarioForense.semSuspensoes();

    private static final CalendarioForense COM_SUSPENSOES = new CalendarioForense(List.of(
            new Suspensao(LocalDate.of(2026, 10, 23), LocalDate.of(2026, 10, 27), "Indisponibilidade do sistema"),
            Suspensao.doDia(LocalDate.of(2026, 11, 2), "Feriado municipal sobreposto a Finados"),
            Suspensao.doDia(LocalDate.of(2026, 12, 22), "Suspensão dentro do recesso"),
            Suspensao.doDia(LocalDate.of(2026, 8, 11), "Dia do Advogado no tribunal")));

    @ParameterizedTest(name = "{0}: {1} é {2}, {3}")
    @MethodSource("diasDesconsiderados")
    void classificaDiasSemContagem(String baseLegal, LocalDate data, MotivoDesconsideracao motivo, String descricao) {
        assertThat(SEM_SUSPENSOES.situacao(data)).isEqualTo(new DiaComRestricao(data, motivo, descricao));
        assertThat(SEM_SUSPENSOES.isDiaUtil(data)).isFalse();
    }

    static Stream<Arguments> diasDesconsiderados() {
        return Stream.of(
                Arguments.of("CPC, art. 216", LocalDate.of(2026, 3, 7), FIM_DE_SEMANA, "Sábado"),
                Arguments.of("CPC, art. 216", LocalDate.of(2026, 3, 8), FIM_DE_SEMANA, "Domingo"),
                Arguments.of("Lei 662/1949", LocalDate.of(2027, 1, 1), FERIADO_NACIONAL, "Confraternização Universal"),
                Arguments.of("Lei 662/1949", LocalDate.of(2026, 4, 21), FERIADO_NACIONAL, "Tiradentes"),
                Arguments.of("Lei 662/1949", LocalDate.of(2026, 5, 1), FERIADO_NACIONAL, "Dia do Trabalho"),
                Arguments.of("Lei 662/1949", LocalDate.of(2026, 9, 7), FERIADO_NACIONAL, "Independência do Brasil"),
                Arguments.of("Lei 6.802/1980", LocalDate.of(2026, 10, 12), FERIADO_NACIONAL, "Nossa Senhora Aparecida"),
                Arguments.of("Lei 662/1949", LocalDate.of(2026, 11, 2), FERIADO_NACIONAL, "Finados"),
                Arguments.of("Lei 662/1949", LocalDate.of(2027, 11, 15), FERIADO_NACIONAL, "Proclamação da República"),
                Arguments.of("Lei 14.759/2023", LocalDate.of(2026, 11, 20), FERIADO_NACIONAL,
                        "Dia Nacional de Zumbi e da Consciência Negra"),
                Arguments.of("Lei 662/1949", LocalDate.of(2026, 12, 25), FERIADO_NACIONAL, "Natal"),
                Arguments.of("Lei 14.759/2023, primeiro ano de vigência", LocalDate.of(2024, 11, 20), FERIADO_NACIONAL,
                        "Dia Nacional de Zumbi e da Consciência Negra"),
                Arguments.of("CPC, art. 216, e Lei 9.093/1995, art. 2º", LocalDate.of(2025, 4, 18), FERIADO_FORENSE,
                        "Sexta-feira Santa"),
                Arguments.of("CPC, art. 216, e Lei 9.093/1995, art. 2º", LocalDate.of(2026, 4, 3), FERIADO_FORENSE,
                        "Sexta-feira Santa"),
                Arguments.of("CPC, art. 216, e Lei 9.093/1995, art. 2º", LocalDate.of(2027, 3, 26), FERIADO_FORENSE,
                        "Sexta-feira Santa"),
                Arguments.of("CPC, art. 216, e Lei 9.093/1995, art. 2º", LocalDate.of(2028, 4, 14), FERIADO_FORENSE,
                        "Sexta-feira Santa"),
                Arguments.of("CPC, art. 216, Carnaval", LocalDate.of(2025, 3, 3), FERIADO_FORENSE, "Carnaval"),
                Arguments.of("CPC, art. 216, Carnaval", LocalDate.of(2025, 3, 4), FERIADO_FORENSE, "Carnaval"),
                Arguments.of("CPC, art. 216, Carnaval", LocalDate.of(2026, 2, 16), FERIADO_FORENSE, "Carnaval"),
                Arguments.of("CPC, art. 216, Carnaval", LocalDate.of(2026, 2, 17), FERIADO_FORENSE, "Carnaval"),
                Arguments.of("CPC, art. 216, Carnaval", LocalDate.of(2027, 2, 8), FERIADO_FORENSE, "Carnaval"),
                Arguments.of("CPC, art. 216, Carnaval", LocalDate.of(2027, 2, 9), FERIADO_FORENSE, "Carnaval"),
                Arguments.of("CPC, art. 216, Carnaval em ano bissexto", LocalDate.of(2028, 2, 28), FERIADO_FORENSE,
                        "Carnaval"),
                Arguments.of("CPC, art. 216, Carnaval em ano bissexto", LocalDate.of(2028, 2, 29), FERIADO_FORENSE,
                        "Carnaval"),
                Arguments.of("CPC, art. 216, Corpus Christi", LocalDate.of(2025, 6, 19), FERIADO_FORENSE,
                        "Corpus Christi"),
                Arguments.of("CPC, art. 216, Corpus Christi", LocalDate.of(2026, 6, 4), FERIADO_FORENSE,
                        "Corpus Christi"),
                Arguments.of("CPC, art. 216, Corpus Christi", LocalDate.of(2027, 5, 27), FERIADO_FORENSE,
                        "Corpus Christi"),
                Arguments.of("CPC, art. 216, Corpus Christi", LocalDate.of(2028, 6, 15), FERIADO_FORENSE,
                        "Corpus Christi"),
                Arguments.of("CPC, art. 220, primeiro dia útil do recesso", LocalDate.of(2026, 12, 21), RECESSO,
                        "Recesso forense"),
                Arguments.of("CPC, art. 220, 20 de dezembro inclusive", LocalDate.of(2027, 12, 20), RECESSO,
                        "Recesso forense"),
                Arguments.of("CPC, art. 220, 31 de dezembro", LocalDate.of(2026, 12, 31), RECESSO, "Recesso forense"),
                Arguments.of("CPC, art. 220, 20 de janeiro inclusive", LocalDate.of(2027, 1, 20), RECESSO,
                        "Recesso forense"),
                Arguments.of("Precedência: domingo de 20 de dezembro", LocalDate.of(2026, 12, 20), FIM_DE_SEMANA,
                        "Domingo"),
                Arguments.of("Precedência: 15 de novembro num domingo", LocalDate.of(2026, 11, 15), FIM_DE_SEMANA,
                        "Domingo"),
                Arguments.of("Precedência: 1º de maio num sábado", LocalDate.of(2027, 5, 1), FIM_DE_SEMANA, "Sábado"));
    }

    @ParameterizedTest(name = "CPC, art. 219: {0} é dia útil, {1}")
    @CsvSource({
            "2026-03-09, segunda-feira comum",
            "2026-02-18, quarta-feira de Cinzas",
            "2026-04-02, quinta-feira Santa",
            "2026-04-06, segunda-feira depois da Páscoa",
            "2026-12-18, sexta-feira antes do recesso",
            "2027-01-21, primeiro dia depois do recesso",
            "2026-10-28, Dia do Servidor Público, sem previsão em lei federal",
            "2023-11-20, 20 de novembro antes da Lei 14.759/2023"
    })
    void reconheceDiasUteis(LocalDate data, String descricao) {
        assertThat(SEM_SUSPENSOES.situacao(data)).isEqualTo(new DiaUtil(data));
        assertThat(SEM_SUSPENSOES.isDiaUtil(data)).isTrue();
    }

    @ParameterizedTest(name = "{0}: {1} é {2}")
    @MethodSource("diasComSuspensaoCadastrada")
    void aplicaSuspensoesComPrecedencia(String regra, LocalDate data, MotivoDesconsideracao motivo, String descricao) {
        assertThat(COM_SUSPENSOES.situacao(data)).isEqualTo(new DiaComRestricao(data, motivo, descricao));
    }

    static Stream<Arguments> diasComSuspensaoCadastrada() {
        return Stream.of(
                Arguments.of("CPC, art. 224, § 1º: primeiro dia da suspensão", LocalDate.of(2026, 10, 23), SUSPENSAO,
                        "Indisponibilidade do sistema"),
                Arguments.of("CPC, art. 224, § 1º: último dia da suspensão", LocalDate.of(2026, 10, 27), SUSPENSAO,
                        "Indisponibilidade do sistema"),
                Arguments.of("Precedência: sábado dentro da suspensão", LocalDate.of(2026, 10, 24), FIM_DE_SEMANA,
                        "Sábado"),
                Arguments.of("Precedência: feriado nacional com suspensão", LocalDate.of(2026, 11, 2),
                        FERIADO_NACIONAL, "Finados"),
                Arguments.of("Precedência: recesso com suspensão", LocalDate.of(2026, 12, 22), RECESSO,
                        "Recesso forense"),
                Arguments.of("CPC, art. 216: feriado local cadastrado", LocalDate.of(2026, 8, 11), SUSPENSAO,
                        "Dia do Advogado no tribunal"));
    }

    @ParameterizedTest(name = "{0}: {1} permite publicação = {2}, conta no prazo = {3}")
    @CsvSource({
            "'CPC, art. 219, dia útil', 2026-03-09, true, true",
            "'CPC, art. 216, fim de semana', 2026-03-07, false, false",
            "'Lei 662/1949, feriado nacional', 2026-04-21, false, false",
            "'CPC, art. 216, feriado forense', 2026-02-16, false, false",
            "'CPC, art. 220, recesso suspende a contagem e não a publicação', 2026-12-21, true, false",
            "'CPC, art. 220, último dia do recesso', 2027-01-20, true, false",
            "'Precedência: domingo no recesso não permite publicação', 2026-12-20, false, false",
            "'Precedência: Natal no recesso não permite publicação', 2026-12-25, false, false"
    })
    void defineEfeitoNaPublicacaoENaContagem(String regra, LocalDate data, boolean publicacao, boolean contagem) {
        assertThat(SEM_SUSPENSOES.permitePublicacao(data)).as("permite publicação").isEqualTo(publicacao);
        assertThat(SEM_SUSPENSOES.contaNoPrazo(data)).as("conta no prazo").isEqualTo(contagem);
    }

    @Test
    void diaForaDaSuspensaoContinuaUtil() {
        assertThat(COM_SUSPENSOES.isDiaUtil(LocalDate.of(2026, 10, 22))).isTrue();
        assertThat(COM_SUSPENSOES.isDiaUtil(LocalDate.of(2026, 10, 28))).isTrue();
    }

    @ParameterizedTest(name = "Lei 11.419/2006, art. 4º, § 3º: depois de {0} o próximo dia útil é {1}")
    @CsvSource({
            "2026-03-09, 2026-03-10",
            "2026-03-06, 2026-03-09",
            "2026-02-13, 2026-02-18",
            "2026-12-18, 2027-01-21",
            "2027-01-20, 2027-01-21"
    })
    void encontraProximoDiaUtil(LocalDate data, LocalDate esperado) {
        assertThat(SEM_SUSPENSOES.proximoDiaUtilApos(data)).isEqualTo(esperado);
    }

    @Test
    void copiaAsSuspensoesRecebidas() {
        var suspensoes = new ArrayList<>(List.of(Suspensao.doDia(LocalDate.of(2026, 3, 9), "Teste")));
        var calendario = new CalendarioForense(suspensoes);

        suspensoes.clear();

        assertThat(calendario.suspensoes()).hasSize(1);
        assertThat(calendario.isDiaUtil(LocalDate.of(2026, 3, 9))).isFalse();
    }
}
