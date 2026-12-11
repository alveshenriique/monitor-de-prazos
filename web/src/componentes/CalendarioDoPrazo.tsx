import { useMemo } from 'react'
import type { Prazo } from '../api/tipos'
import {
  contarMotivos,
  descreverMotivo,
  montarDiasDoPrazo,
  montarMeses,
  type CelulaDoCalendario,
  type DiaDoPrazo,
} from '../dominio/calendario'
import { CABECALHO_DA_SEMANA, dataPorExtenso } from '../dominio/datas'
import estilos from './CalendarioDoPrazo.module.css'

const NOMES_DOS_DIAS = ['domingo', 'segunda', 'terça', 'quarta', 'quinta', 'sexta', 'sábado']

function classeDoMotivo(motivo: string): string {
  switch (motivo) {
    case 'FIM_DE_SEMANA':
      return 'fimDeSemana'
    case 'FERIADO_NACIONAL':
    case 'FERIADO_FORENSE':
      return 'feriado'
    case 'RECESSO':
      return 'recesso'
    case 'SUSPENSAO_DE_PRAZO':
      return 'suspensao'
    case 'EXPEDIENTE_ALTERADO':
      return 'expediente'
    default:
      return 'outro'
  }
}

/** O texto curto dentro da célula e a descrição completa lida pelo leitor de tela. */
function descreverDia(dia: DiaDoPrazo): { marca: string; descricao: string } {
  switch (dia.tipo) {
    case 'disponibilizacao':
      return { marca: 'DJe', descricao: 'disponibilização no DJe' }
    case 'publicacao':
      return { marca: 'Publicação', descricao: 'publicação, fora da contagem' }
    case 'contado': {
      const marca = dia.vencimento ? 'Vence' : dia.inicio ? 'Início' : ''
      const papel = dia.vencimento ? ', vencimento' : dia.inicio ? ', início da contagem' : ''
      return { marca, descricao: `dia ${dia.ordem} do prazo${papel}` }
    }
    case 'desconsiderado': {
      const motivo = descreverMotivo(dia.motivo)
      return {
        marca: motivo.rotulo || dia.descricao,
        descricao: `não contado, ${motivo.nome.toLowerCase()}: ${dia.descricao}`,
      }
    }
  }
}

function Celula({ celula }: { celula: CelulaDoCalendario | null }) {
  if (!celula) return <td className={estilos.vazia} />
  const dia = celula.doPrazo
  if (!dia) {
    return (
      <td className={estilos.foraDoPrazo}>
        <span className={estilos.numeroDoDia}>{celula.dia}</span>
      </td>
    )
  }
  const { marca, descricao } = descreverDia(dia)
  const tipo = dia.tipo === 'desconsiderado' ? classeDoMotivo(dia.motivo) : dia.tipo
  const rotulo = `${dataPorExtenso(celula.data)}: ${descricao}`
  return (
    <td
      className={estilos.dia}
      data-tipo={tipo}
      data-vencimento={(dia.tipo === 'contado' && dia.vencimento) || undefined}
      title={rotulo}
    >
      <span className="visualmente-oculto">{rotulo}</span>
      <span aria-hidden="true" className={estilos.numeroDoDia}>
        {celula.dia}
      </span>
      {dia.tipo === 'contado' && (
        <span aria-hidden="true" className={estilos.ordem}>
          {dia.ordem}
        </span>
      )}
      {marca && (
        <span aria-hidden="true" className={estilos.marca}>
          {marca}
        </span>
      )}
    </td>
  )
}

/**
 * Os meses que o prazo atravessa, com cada dia da disponibilização ao vencimento marcado: os dias contados
 * numerados e os desconsiderados riscados, com o motivo.
 */
export function CalendarioDoPrazo({ prazo }: { prazo: Prazo }) {
  const dias = useMemo(() => montarDiasDoPrazo(prazo), [prazo])
  const meses = useMemo(() => montarMeses(dias), [dias])
  const motivos = useMemo(() => contarMotivos(dias), [dias])
  const contados = dias.filter((dia) => dia.tipo === 'contado').length

  return (
    <div className={estilos.calendario}>
      <div className={estilos.meses}>
        {meses.map((mes) => (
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
              {mes.semanas.map((semana, i) => (
                <tr key={i}>
                  {semana.map((celula, j) => (
                    <Celula key={celula?.data ?? `vazia-${j}`} celula={celula} />
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        ))}
      </div>
      <dl className={estilos.legenda} aria-label="Legenda do calendário">
        <div data-tipo="contado">
          <dt>Dias contados</dt>
          <dd className="numeros">{contados}</dd>
        </div>
        {motivos.map((motivo) => (
          <div key={motivo.motivo} data-tipo={classeDoMotivo(motivo.motivo)}>
            <dt>{motivo.nome}</dt>
            <dd className="numeros">{motivo.quantidade}</dd>
          </div>
        ))}
      </dl>
    </div>
  )
}
