package com.monitordeprazos.prazos.domain.service;

import com.monitordeprazos.prazos.domain.model.CalendarioForense;
import com.monitordeprazos.prazos.domain.model.DiaDesconsiderado;
import com.monitordeprazos.prazos.domain.model.Prazo;
import com.monitordeprazos.prazos.domain.model.Publicacao;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Calcula o vencimento de um prazo em dias úteis a partir da disponibilização no DJe.
 *
 * <ol>
 *   <li>Publicação: primeiro dia útil seguinte à disponibilização. Lei 11.419/2006, art. 4º, § 3º.</li>
 *   <li>Início: primeiro dia útil seguinte à publicação, que é o dia 1. CPC, art. 224, § 3º.</li>
 *   <li>Vencimento: N-ésimo dia útil a partir do início. CPC, art. 219.</li>
 * </ol>
 *
 * As regras completas e os casos de referência estão em docs/REGRAS-DE-PRAZO.md.
 */
public final class CalculadoraDePrazo {

    public Prazo calcular(Publicacao publicacao, CalendarioForense calendario) {
        Objects.requireNonNull(publicacao, "publicacao");
        Objects.requireNonNull(calendario, "calendario");

        LocalDate dataPublicacao = calendario.proximoDiaUtilApos(publicacao.dataDisponibilizacao());
        LocalDate inicioContagem = calendario.proximoDiaUtilApos(dataPublicacao);
        LocalDate vencimento = inicioContagem;
        for (int diaContado = 2; diaContado <= publicacao.prazoEmDias(); diaContado++) {
            vencimento = calendario.proximoDiaUtilApos(vencimento);
        }

        return new Prazo(
                publicacao.numeroProcesso(),
                publicacao.dataDisponibilizacao(),
                dataPublicacao,
                inicioContagem,
                vencimento,
                publicacao.prazoEmDias(),
                diasDesconsiderados(publicacao.dataDisponibilizacao(), vencimento, calendario));
    }

    private static List<DiaDesconsiderado> diasDesconsiderados(
            LocalDate disponibilizacao, LocalDate vencimento, CalendarioForense calendario) {
        return disponibilizacao.plusDays(1)
                .datesUntil(vencimento.plusDays(1))
                .map(calendario::situacao)
                .<DiaDesconsiderado>mapMulti((situacao, saida) -> {
                    if (situacao instanceof DiaDesconsiderado dia) {
                        saida.accept(dia);
                    }
                })
                .toList();
    }
}
