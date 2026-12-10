package com.monitordeprazos.prazos.domain.service;

import com.monitordeprazos.prazos.domain.model.CalendarioForense;
import com.monitordeprazos.prazos.domain.model.DiaComRestricao;
import com.monitordeprazos.prazos.domain.model.DiaDesconsiderado;
import com.monitordeprazos.prazos.domain.model.DiaUtil;
import com.monitordeprazos.prazos.domain.model.Prazo;
import com.monitordeprazos.prazos.domain.model.Publicacao;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Calcula o vencimento de um prazo a partir da disponibilização no DJe.
 *
 * <ol>
 *   <li>Publicação: primeiro dia com expediente seguinte à disponibilização. O recesso não impede a publicação.
 *       Lei 11.419/2006, art. 4º, § 3º.</li>
 *   <li>Início: primeiro dia útil pleno seguinte à publicação, que é o dia 1. Um dia de expediente alterado
 *       prorroga o início. CPC, art. 224, § 1º e § 3º, e art. 220.</li>
 *   <li>Contagem: dias que contam no prazo, até o N-ésimo. Expediente alterado no meio conta normalmente.
 *       CPC, art. 219.</li>
 *   <li>Vencimento: se o N-ésimo dia for de expediente alterado, prorroga para o próximo dia útil pleno.
 *       CPC, art. 224, § 1º, e Resolução CNJ 185/2013.</li>
 * </ol>
 *
 * As regras completas e os casos de referência estão em docs/REGRAS-DE-PRAZO.md.
 */
public final class CalculadoraDePrazo {

    public Prazo calcular(Publicacao publicacao, CalendarioForense calendario) {
        Objects.requireNonNull(publicacao, "publicacao");
        Objects.requireNonNull(calendario, "calendario");

        LocalDate disponibilizacao = publicacao.dataDisponibilizacao();
        LocalDate dataPublicacao = proximoApos(disponibilizacao, calendario::permitePublicacao);
        LocalDate inicioContagem = calendario.proximoDiaUtilApos(dataPublicacao);

        Set<LocalDate> diasContados = new HashSet<>();
        LocalDate vencimento = inicioContagem;
        diasContados.add(vencimento);
        while (diasContados.size() < publicacao.prazoEmDias()) {
            vencimento = proximoApos(vencimento, calendario::contaNoPrazo);
            diasContados.add(vencimento);
        }
        if (!calendario.isDiaUtil(vencimento)) {
            diasContados.remove(vencimento);
            vencimento = calendario.proximoDiaUtilApos(vencimento);
            diasContados.add(vencimento);
        }

        return new Prazo(
                publicacao.numeroProcesso(),
                disponibilizacao,
                dataPublicacao,
                inicioContagem,
                vencimento,
                publicacao.prazoEmDias(),
                diasDesconsiderados(disponibilizacao, dataPublicacao, vencimento, diasContados, calendario));
    }

    private static LocalDate proximoApos(LocalDate data, Predicate<LocalDate> aceita) {
        LocalDate candidato = data.plusDays(1);
        while (!aceita.test(candidato)) {
            candidato = candidato.plusDays(1);
        }
        return candidato;
    }

    /**
     * Dias entre a disponibilização e o vencimento que não são a publicação nem um dia contado.
     */
    private static List<DiaDesconsiderado> diasDesconsiderados(LocalDate disponibilizacao, LocalDate dataPublicacao,
            LocalDate vencimento, Set<LocalDate> diasContados, CalendarioForense calendario) {
        return disponibilizacao.plusDays(1)
                .datesUntil(vencimento.plusDays(1))
                .filter(data -> !data.equals(dataPublicacao) && !diasContados.contains(data))
                .map(data -> switch (calendario.situacao(data)) {
                    case DiaComRestricao dia -> new DiaDesconsiderado(dia.data(), dia.motivo(), dia.descricao());
                    case DiaUtil dia -> throw new IllegalStateException(
                            "Dia útil %s ficou fora da contagem.".formatted(dia.data()));
                })
                .toList();
    }
}
