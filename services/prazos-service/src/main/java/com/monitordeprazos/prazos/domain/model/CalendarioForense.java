package com.monitordeprazos.prazos.domain.model;

import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.FERIADO_FORENSE;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.FERIADO_NACIONAL;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.FIM_DE_SEMANA;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.RECESSO;
import static com.monitordeprazos.prazos.domain.model.MotivoDesconsideracao.SUSPENSAO;

import java.time.LocalDate;
import java.time.Month;
import java.time.MonthDay;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Diz se uma data é dia útil para contagem de prazo e, se não for, por qual motivo.
 *
 * <p>Considera fins de semana, feriados nacionais fixos, feriados móveis calculados a partir da Páscoa,
 * o recesso de 20 de dezembro a 20 de janeiro e as suspensões cadastradas recebidas no construtor.
 * Quando um dia tem mais de um motivo, vale a ordem de {@link MotivoDesconsideracao}.
 * As regras e a base legal estão em docs/REGRAS-DE-PRAZO.md.
 */
public final class CalendarioForense {

    /**
     * Feriado nacional de data fixa. {@code vigenteDesde} é o primeiro ano em que o feriado vale;
     * só o 20 de novembro, criado pela Lei 14.759/2023, tem vigência modelada.
     */
    private record FeriadoFixo(String nome, int vigenteDesde) {

        FeriadoFixo(String nome) {
            this(nome, Integer.MIN_VALUE);
        }

        boolean vigenteEm(int ano) {
            return ano >= vigenteDesde;
        }
    }

    private static final Map<MonthDay, FeriadoFixo> FERIADOS_NACIONAIS_FIXOS = Map.of(
            MonthDay.of(Month.JANUARY, 1), new FeriadoFixo("Confraternização Universal"),
            MonthDay.of(Month.APRIL, 21), new FeriadoFixo("Tiradentes"),
            MonthDay.of(Month.MAY, 1), new FeriadoFixo("Dia do Trabalho"),
            MonthDay.of(Month.SEPTEMBER, 7), new FeriadoFixo("Independência do Brasil"),
            MonthDay.of(Month.OCTOBER, 12), new FeriadoFixo("Nossa Senhora Aparecida"),
            MonthDay.of(Month.NOVEMBER, 2), new FeriadoFixo("Finados"),
            MonthDay.of(Month.NOVEMBER, 15), new FeriadoFixo("Proclamação da República"),
            MonthDay.of(Month.NOVEMBER, 20), new FeriadoFixo("Dia Nacional de Zumbi e da Consciência Negra", 2024),
            MonthDay.of(Month.DECEMBER, 25), new FeriadoFixo("Natal"));

    private static final MonthDay INICIO_RECESSO = MonthDay.of(Month.DECEMBER, 20);
    private static final MonthDay FIM_RECESSO = MonthDay.of(Month.JANUARY, 20);

    private final List<Suspensao> suspensoes;

    public CalendarioForense(Collection<Suspensao> suspensoes) {
        this.suspensoes = List.copyOf(Objects.requireNonNull(suspensoes, "suspensoes"));
    }

    public static CalendarioForense semSuspensoes() {
        return new CalendarioForense(List.of());
    }

    public List<Suspensao> suspensoes() {
        return suspensoes;
    }

    public SituacaoDoDia situacao(LocalDate data) {
        Objects.requireNonNull(data, "data");
        Optional<DiaDesconsiderado> desconsiderado = fimDeSemana(data)
                .or(() -> feriadoNacional(data))
                .or(() -> feriadoForense(data))
                .or(() -> recesso(data))
                .or(() -> suspensao(data));
        return desconsiderado.isPresent() ? desconsiderado.get() : new DiaUtil(data);
    }

    public boolean isDiaUtil(LocalDate data) {
        return situacao(data) instanceof DiaUtil;
    }

    /**
     * Primeiro dia útil estritamente posterior à data informada.
     */
    public LocalDate proximoDiaUtilApos(LocalDate data) {
        LocalDate candidato = data.plusDays(1);
        while (!isDiaUtil(candidato)) {
            candidato = candidato.plusDays(1);
        }
        return candidato;
    }

    private static Optional<DiaDesconsiderado> fimDeSemana(LocalDate data) {
        return switch (data.getDayOfWeek()) {
            case SATURDAY -> Optional.of(new DiaDesconsiderado(data, FIM_DE_SEMANA, "Sábado"));
            case SUNDAY -> Optional.of(new DiaDesconsiderado(data, FIM_DE_SEMANA, "Domingo"));
            default -> Optional.empty();
        };
    }

    private static Optional<DiaDesconsiderado> feriadoNacional(LocalDate data) {
        return Optional.ofNullable(FERIADOS_NACIONAIS_FIXOS.get(MonthDay.from(data)))
                .filter(feriado -> feriado.vigenteEm(data.getYear()))
                .map(feriado -> new DiaDesconsiderado(data, FERIADO_NACIONAL, feriado.nome()));
    }

    private static Optional<DiaDesconsiderado> feriadoForense(LocalDate data) {
        LocalDate pascoa = Pascoa.domingoDePascoa(data.getYear());
        if (data.equals(pascoa.minusDays(48)) || data.equals(pascoa.minusDays(47))) {
            return Optional.of(new DiaDesconsiderado(data, FERIADO_FORENSE, "Carnaval"));
        }
        if (data.equals(pascoa.minusDays(2))) {
            return Optional.of(new DiaDesconsiderado(data, FERIADO_FORENSE, "Sexta-feira Santa"));
        }
        if (data.equals(pascoa.plusDays(60))) {
            return Optional.of(new DiaDesconsiderado(data, FERIADO_FORENSE, "Corpus Christi"));
        }
        return Optional.empty();
    }

    private static Optional<DiaDesconsiderado> recesso(LocalDate data) {
        MonthDay diaDoAno = MonthDay.from(data);
        boolean noRecesso = !diaDoAno.isBefore(INICIO_RECESSO) || !diaDoAno.isAfter(FIM_RECESSO);
        return noRecesso
                ? Optional.of(new DiaDesconsiderado(data, RECESSO, "Recesso forense"))
                : Optional.empty();
    }

    private Optional<DiaDesconsiderado> suspensao(LocalDate data) {
        return suspensoes.stream()
                .filter(suspensao -> suspensao.contem(data))
                .findFirst()
                .map(suspensao -> new DiaDesconsiderado(data, SUSPENSAO, suspensao.motivo()));
    }
}
