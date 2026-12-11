import { useMemo } from 'react'
import type { Prazo } from '../api/tipos'
import {
  descreverMotivo,
  montarDiasDoPrazo,
  montarMeses,
  montarPeriodos,
  rotuloDoPeriodo,
  type CelulaDoCalendario,
  type DiaDoPrazo,
  type PeriodoNaoContado,
} from '../dominio/calendario'
import { CABECALHO_DA_SEMANA, dataPorExtenso } from '../dominio/datas'
import estilos from './CalendarioDoPrazo.module.css'

const NOMES_DOS_DIAS = ['domingo', 'segunda', 'terça', 'quarta', 'quinta', 'sexta', 'sábado']

/** Trechos menores que isso não têm espaço para o rótulo da faixa. */
const CELULAS_PARA_O_ROTULO = 3

/** A descrição completa lida pelo leitor de tela e mostrada no tooltip. */
function descreverDia(dia: DiaDoPrazo): string {
  switch (dia.tipo) {
    case 'disponibilizacao':
      return 'disponibilização no DJe'
    case 'publicacao':
      return 'publicação, fora da contagem'
    case 'contado': {
      const papel = dia.vencimento ? ', vencimento' : dia.inicio ? ', início da contagem' : ''
      return `dia ${dia.ordem} do prazo${papel}`
    }
    case 'desconsiderado':
      return `não contado, ${descreverMotivo(dia.motivo).nome.toLowerCase()}: ${dia.descricao}`
  }
}

/**
 * A marca discreta dentro do dia. Dias de um período não repetem o motivo da faixa, mas um feriado dentro do
 * recesso mostra que foi contado como feriado.
 */
function marcaDoDia(dia: DiaDoPrazo, periodo: PeriodoNaoContado | undefined): string {
  switch (dia.tipo) {
    case 'disponibilizacao':
      return 'DJe'
    case 'publicacao':
      return 'publ.'
    case 'contado':
      return dia.vencimento ? 'vence' : ''
    case 'desconsiderado':
      return periodo?.motivo === dia.motivo ? '' : descreverMotivo(dia.motivo).abreviacao
  }
}

interface Faixa {
  periodo: PeriodoNaoContado
  /** Posição do dia no trecho da faixa dentro da semana, para arredondar as pontas. */
  inicio: boolean
  fim: boolean
  /** O rótulo aparece uma vez por mês, no primeiro trecho com espaço para ele. */
  rotulo: string | null
}

interface PropsDaCelula {
  celula: CelulaDoCalendario | null
  faixa: Faixa | undefined
}

function Celula({ celula, faixa }: PropsDaCelula) {
  if (!celula) return <td className={estilos.vazia} />
  const dia = celula.doPrazo
  if (!dia) {
    return (
      <td className={estilos.foraDoPrazo}>
        <span className={estilos.caixa}>
          <span className={estilos.numeroDoDia}>{celula.dia}</span>
        </span>
      </td>
    )
  }
  const rotulo = `${dataPorExtenso(celula.data)}: ${descreverDia(dia)}`
  const marca = marcaDoDia(dia, faixa?.periodo)
  const vencimento = dia.tipo === 'contado' && dia.vencimento
  return (
    <td
      className={estilos.dia}
      data-tipo={dia.tipo}
      data-vencimento={vencimento || undefined}
      data-faixa={faixa ? 'sim' : undefined}
      data-inicio-da-faixa={faixa?.inicio || undefined}
      data-fim-da-faixa={faixa?.fim || undefined}
      title={rotulo}
    >
      <span className="visualmente-oculto">{rotulo}</span>
      <span className={estilos.caixa} aria-hidden="true">
        <span className={estilos.numeroDoDia}>{celula.dia}</span>
        {dia.tipo === 'contado' && <span className={estilos.ordem}>{dia.ordem}</span>}
        {marca && <span className={estilos.marca}>{marca}</span>}
        {faixa?.rotulo && <span className={estilos.rotuloDaFaixa}>{faixa.rotulo}</span>}
      </span>
    </td>
  )
}

/** Para cada dia de um período, a posição no trecho da semana e se o trecho leva o rótulo do mês. */
function montarFaixas(
  semanas: readonly (readonly (CelulaDoCalendario | null)[])[],
  periodoDoDia: ReadonlyMap<string, PeriodoNaoContado>,
): Map<string, Faixa> {
  const faixas = new Map<string, Faixa>()
  const rotulados = new Set<PeriodoNaoContado>()
  for (const semana of semanas) {
    let i = 0
    while (i < semana.length) {
      const periodo = periodoDoDia.get(semana[i]?.data ?? '')
      if (!periodo) {
        i++
        continue
      }
      let fim = i
      while (fim + 1 < semana.length && periodoDoDia.get(semana[fim + 1]?.data ?? '') === periodo) {
        fim++
      }
      const comRotulo = !rotulados.has(periodo) && fim - i + 1 >= CELULAS_PARA_O_ROTULO
      if (comRotulo) rotulados.add(periodo)
      for (let j = i; j <= fim; j++) {
        const data = semana[j]?.data
        if (data) {
          faixas.set(data, {
            periodo,
            inicio: j === i,
            fim: j === fim,
            rotulo: comRotulo && j === i ? rotuloDoPeriodo(periodo) : null,
          })
        }
      }
      i = fim + 1
    }
  }
  return faixas
}

/**
 * Os meses que o prazo atravessa. Os dias contados aparecem na cor de destaque com a ordem da contagem, e os
 * que não contam ficam em cinza claro. Um período seguido fora da contagem, como o recesso, vira uma faixa
 * com um rótulo só.
 */
export function CalendarioDoPrazo({ prazo }: { prazo: Prazo }) {
  const dias = useMemo(() => montarDiasDoPrazo(prazo), [prazo])
  const meses = useMemo(() => montarMeses(dias), [dias])
  const periodoDoDia = useMemo(() => {
    const mapa = new Map<string, PeriodoNaoContado>()
    for (const periodo of montarPeriodos(dias)) {
      for (const dia of dias) {
        if (dia.data >= periodo.inicio && dia.data <= periodo.fim) mapa.set(dia.data, periodo)
      }
    }
    return mapa
  }, [dias])

  return (
    <div className={estilos.calendario}>
      <div className={estilos.meses}>
        {meses.map((mes) => {
          // Semanas sem nenhum dia do prazo só ocupariam espaço; o calendário mostra as que importam.
          const semanas = mes.semanas.filter((semana) =>
            semana.some((celula) => celula?.doPrazo != null),
          )
          const faixas = montarFaixas(semanas, periodoDoDia)
          return (
            <table key={mes.chave} className={estilos.mes}>
              <caption>{mes.titulo}</caption>
              <thead>
                <tr>
                  {CABECALHO_DA_SEMANA.map((dia, i) => (
                    <th key={dia} scope="col" abbr={NOMES_DOS_DIAS[i]}>
                      {dia}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {semanas.map((semana, i) => (
                  <tr key={i}>
                    {semana.map((celula, j) => (
                      <Celula
                        key={celula?.data ?? `vazia-${j}`}
                        celula={celula}
                        faixa={celula ? faixas.get(celula.data) : undefined}
                      />
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          )
        })}
      </div>
      <ul className={estilos.legenda} aria-label="Legenda do calendário">
        <li data-tipo="contado">Dia contado, com a ordem</li>
        <li data-tipo="vencimento">Vencimento</li>
        <li data-tipo="desconsiderado">Não conta</li>
        <li data-tipo="marco">Disponibilização e publicação</li>
      </ul>
    </div>
  )
}
