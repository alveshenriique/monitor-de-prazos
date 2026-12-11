import {
  CABECALHO_DA_SEMANA,
  diasEntre,
  formatarDiaEMes,
  mesPorExtenso,
  paraDate,
  somarDias,
  type DataIso,
} from './datas'
import { recessoQueContem, type PeriodoLegal } from './recesso'

export interface DiaDesconsiderado {
  data: DataIso
  motivo: string
  descricao: string
}

export interface DatasDoPrazo {
  dataDisponibilizacao: DataIso
  dataPublicacao: DataIso
  inicioContagem: DataIso
  vencimento: DataIso
  diasDesconsiderados: readonly DiaDesconsiderado[]
}

export type DiaDoPrazo =
  | { tipo: 'disponibilizacao'; data: DataIso }
  | { tipo: 'publicacao'; data: DataIso }
  | { tipo: 'contado'; data: DataIso; ordem: number; inicio: boolean; vencimento: boolean }
  | { tipo: 'desconsiderado'; data: DataIso; motivo: string; descricao: string }

interface DescricaoDoMotivo {
  nome: string
  /** Abreviação discreta dentro da célula. Vazia no fim de semana, que a coluna já mostra. */
  abreviacao: string
}

export const MOTIVOS: Record<string, DescricaoDoMotivo> = {
  FIM_DE_SEMANA: { nome: 'Fim de semana', abreviacao: '' },
  FERIADO_NACIONAL: { nome: 'Feriado nacional', abreviacao: 'fer.' },
  FERIADO_FORENSE: { nome: 'Feriado forense', abreviacao: 'fer.' },
  RECESSO: { nome: 'Recesso forense', abreviacao: 'rec.' },
  SUSPENSAO_DE_PRAZO: { nome: 'Suspensão de prazo', abreviacao: 'susp.' },
  EXPEDIENTE_ALTERADO: { nome: 'Expediente alterado', abreviacao: 'exp.' },
}

/** Motivos novos do prazos-service aparecem pelo próprio código até o painel conhecê-los. */
export function descreverMotivo(motivo: string): DescricaoDoMotivo {
  return MOTIVOS[motivo] ?? { nome: motivo, abreviacao: '' }
}

/**
 * Cada dia da disponibilização ao vencimento. Um dia que não é a disponibilização, a publicação nem um dia
 * desconsiderado é um dia contado, numerado a partir do início da contagem.
 */
export function montarDiasDoPrazo(prazo: DatasDoPrazo): DiaDoPrazo[] {
  const desconsiderados = new Map(prazo.diasDesconsiderados.map((dia) => [dia.data, dia]))
  const total = diasEntre(prazo.dataDisponibilizacao, prazo.vencimento)
  const dias: DiaDoPrazo[] = []
  let ordem = 0
  for (let i = 0; i <= total; i++) {
    const data = somarDias(prazo.dataDisponibilizacao, i)
    const desconsiderado = desconsiderados.get(data)
    if (data === prazo.dataDisponibilizacao) {
      dias.push({ tipo: 'disponibilizacao', data })
    } else if (data === prazo.dataPublicacao) {
      dias.push({ tipo: 'publicacao', data })
    } else if (desconsiderado) {
      dias.push({
        tipo: 'desconsiderado',
        data,
        motivo: desconsiderado.motivo,
        descricao: desconsiderado.descricao,
      })
    } else {
      ordem++
      dias.push({
        tipo: 'contado',
        data,
        ordem,
        inicio: data === prazo.inicioContagem,
        vencimento: data === prazo.vencimento,
      })
    }
  }
  return dias
}

export interface MesDoCalendario {
  chave: string
  titulo: string
  /** Semanas de domingo a sábado. `null` completa a primeira e a última semana do mês. */
  semanas: (CelulaDoCalendario | null)[][]
}

export interface CelulaDoCalendario {
  data: DataIso
  dia: number
  /** O dia dentro do prazo, ou `null` para os dias do mês fora do intervalo. */
  doPrazo: DiaDoPrazo | null
}

/** Os meses que o prazo atravessa, completos, com os dias do prazo marcados. */
export function montarMeses(dias: readonly DiaDoPrazo[]): MesDoCalendario[] {
  const primeiro = dias[0]
  const ultimo = dias.at(-1)
  if (!primeiro || !ultimo) return []
  const porData = new Map(dias.map((dia) => [dia.data, dia]))
  const meses: MesDoCalendario[] = []
  let inicioDoMes = `${primeiro.data.slice(0, 7)}-01`
  while (inicioDoMes <= ultimo.data) {
    const celulas: (CelulaDoCalendario | null)[] = Array.from(
      { length: paraDate(inicioDoMes).getUTCDay() },
      () => null,
    )
    let data = inicioDoMes
    while (data.slice(0, 7) === inicioDoMes.slice(0, 7)) {
      celulas.push({ data, dia: paraDate(data).getUTCDate(), doPrazo: porData.get(data) ?? null })
      data = somarDias(data, 1)
    }
    while (celulas.length % CABECALHO_DA_SEMANA.length !== 0) {
      celulas.push(null)
    }
    const semanas: (CelulaDoCalendario | null)[][] = []
    for (let i = 0; i < celulas.length; i += 7) {
      semanas.push(celulas.slice(i, i + 7))
    }
    meses.push({ chave: inicioDoMes.slice(0, 7), titulo: mesPorExtenso(inicioDoMes), semanas })
    inicioDoMes = data
  }
  return meses
}

export interface ContagemDoMotivo {
  motivo: string
  nome: string
  quantidade: number
}

/** Quantos dias cada motivo tirou da contagem, na ordem em que aparecem. */
export function contarMotivos(dias: readonly DiaDoPrazo[]): ContagemDoMotivo[] {
  const contagem = new Map<string, ContagemDoMotivo>()
  for (const dia of dias) {
    if (dia.tipo !== 'desconsiderado') continue
    const atual = contagem.get(dia.motivo)
    if (atual) {
      atual.quantidade++
    } else {
      contagem.set(dia.motivo, {
        motivo: dia.motivo,
        nome: descreverMotivo(dia.motivo).nome,
        quantidade: 1,
      })
    }
  }
  return [...contagem.values()]
}

/** Dias seguidos fora da contagem a partir dos quais o calendário mostra uma faixa com rótulo único. */
const TAMANHO_MINIMO_DO_PERIODO = 3

type DiaDesconsideradoDoPrazo = Extract<DiaDoPrazo, { tipo: 'desconsiderado' }>

export interface PeriodoNaoContado {
  /** O primeiro e o último dia desenhados na faixa. */
  inicio: DataIso
  fim: DataIso
  /** O motivo que mais aparece no período, sem contar o fim de semana. */
  motivo: string
  nome: string
  quantidade: number
  /**
   * As datas do rótulo. No recesso é o período legal, de 20/12 a 20/01, mesmo quando a faixa começa
   * depois, num dia em que o fim de semana ou a publicação vieram antes; nos outros motivos, a própria faixa.
   */
  vigencia: PeriodoLegal
  dias: readonly DiaDesconsideradoDoPrazo[]
}

/**
 * Sequências de dias seguidos fora da contagem, como o recesso, que o calendário mostra como uma faixa só.
 * Um período precisa de pelo menos três dias e de um motivo além do fim de semana, que sozinho não forma
 * período.
 */
export function montarPeriodos(dias: readonly DiaDoPrazo[]): PeriodoNaoContado[] {
  const periodos: PeriodoNaoContado[] = []
  let sequencia: DiaDesconsideradoDoPrazo[] = []
  const fechar = () => {
    const primeiro = sequencia[0]
    const ultimo = sequencia.at(-1)
    if (primeiro && ultimo && sequencia.length >= TAMANHO_MINIMO_DO_PERIODO) {
      const porMotivo = new Map<string, number>()
      for (const dia of sequencia) {
        if (dia.motivo !== 'FIM_DE_SEMANA') {
          porMotivo.set(dia.motivo, (porMotivo.get(dia.motivo) ?? 0) + 1)
        }
      }
      let motivo: string | null = null
      for (const [candidato, quantidade] of porMotivo) {
        if (motivo === null || quantidade > (porMotivo.get(motivo) ?? 0)) motivo = candidato
      }
      if (motivo !== null) {
        const dominante = motivo
        const diaDoMotivo = sequencia.find((dia) => dia.motivo === dominante)
        const legal =
          dominante === 'RECESSO' && diaDoMotivo ? recessoQueContem(diaDoMotivo.data) : null
        periodos.push({
          inicio: primeiro.data,
          fim: ultimo.data,
          motivo,
          nome: descreverMotivo(motivo).nome,
          quantidade: sequencia.length,
          vigencia: legal ?? { inicio: primeiro.data, fim: ultimo.data },
          dias: sequencia,
        })
      }
    }
    sequencia = []
  }
  for (const dia of dias) {
    if (dia.tipo === 'desconsiderado') {
      sequencia.push(dia)
    } else {
      fechar()
    }
  }
  fechar()
  return periodos
}

/** Rótulo da faixa do período. Ex.: Recesso forense, 20/12 a 20/01. */
export function rotuloDoPeriodo(periodo: PeriodoNaoContado): string {
  const { inicio, fim } = periodo.vigencia
  return `${periodo.nome}, ${formatarDiaEMes(inicio)} a ${formatarDiaEMes(fim)}`
}

const DENTRO_DO: Record<string, string> = {
  RECESSO: 'Dentro do recesso',
  SUSPENSAO_DE_PRAZO: 'Dentro da suspensão de prazo',
}

/**
 * Explica os dias de outro motivo dentro de uma faixa, que a frase conta pelo próprio motivo. Ex.: Dentro do
 * recesso, Natal e Confraternização Universal contam como feriados e 8 dias como fim de semana.
 */
function explicarPeriodo(periodo: PeriodoNaoContado): string | null {
  const feriados = periodo.dias.filter(
    (dia) => feriado(dia.motivo) && dia.motivo !== periodo.motivo,
  )
  const finsDeSemana = periodo.dias.filter((dia) => dia.motivo === 'FIM_DE_SEMANA').length
  const partes: string[] = []
  if (feriados.length > 0) {
    const nomes =
      feriados.length <= 3
        ? juntar(feriados.map((dia) => dia.descricao))
        : `${feriados.length} dias`
    partes.push(
      feriados.length === 1 ? `${nomes} conta como feriado` : `${nomes} contam como feriados`,
    )
  }
  if (finsDeSemana > 0) {
    const verbo = partes.length > 0 ? '' : finsDeSemana === 1 ? 'conta ' : 'contam '
    partes.push(
      `${finsDeSemana === 1 ? '1 dia' : `${finsDeSemana} dias`} ${verbo}como fim de semana`,
    )
  }
  if (partes.length === 0) return null
  const abertura = DENTRO_DO[periodo.motivo] ?? `Dentro do período de ${periodo.nome.toLowerCase()}`
  return `${abertura}, ${juntar(partes)}.`
}

function feriado(motivo: string): boolean {
  return motivo === 'FERIADO_NACIONAL' || motivo === 'FERIADO_FORENSE'
}

function descreverQuantidade(motivo: string, nome: string, quantidade: number): string {
  switch (motivo) {
    case 'FERIADOS':
      return quantidade === 1 ? '1 feriado' : `${quantidade} feriados`
    case 'RECESSO':
      return `${quantidade} de recesso`
    case 'FIM_DE_SEMANA':
      return `${quantidade} de fim de semana`
    default:
      return `${quantidade} de ${nome.toLowerCase()}`
  }
}

function juntar(partes: readonly string[]): string {
  if (partes.length <= 1) return partes.join('')
  return `${partes.slice(0, -1).join(', ')} e ${partes.at(-1) ?? ''}`
}

/**
 * Uma frase que resume o cálculo. Ex.: 5 dias úteis contados entre 21/01 e 27/01. Da disponibilização ao
 * vencimento, 34 dias não contaram: 20 de recesso, 12 de fim de semana e 2 feriados.
 */
export function resumirPrazo(dias: readonly DiaDoPrazo[]): string {
  const contados = dias.filter((dia) => dia.tipo === 'contado')
  const primeiro = contados[0]
  const ultimo = contados.at(-1)
  if (!primeiro || !ultimo) return ''
  const quantos =
    contados.length === 1 ? '1 dia útil contado' : `${contados.length} dias úteis contados`
  const quando =
    primeiro === ultimo
      ? `em ${formatarDiaEMes(primeiro.data)}`
      : `entre ${formatarDiaEMes(primeiro.data)} e ${formatarDiaEMes(ultimo.data)}`

  const grupos = new Map<string, { nome: string; quantidade: number }>()
  for (const motivo of contarMotivos(dias)) {
    const chave = feriado(motivo.motivo) ? 'FERIADOS' : motivo.motivo
    const atual = grupos.get(chave)
    grupos.set(chave, {
      nome: motivo.nome,
      quantidade: (atual?.quantidade ?? 0) + motivo.quantidade,
    })
  }
  const naoContados = [...grupos.values()].reduce((soma, grupo) => soma + grupo.quantidade, 0)
  if (naoContados === 0) {
    return `${quantos} ${quando}. Nenhum dia deixou de contar.`
  }
  const partes = [...grupos.entries()]
    .sort(([, a], [, b]) => b.quantidade - a.quantidade)
    .map(([motivo, grupo]) => descreverQuantidade(motivo, grupo.nome, grupo.quantidade))
  const verbo = naoContados === 1 ? '1 dia não contou' : `${naoContados} dias não contaram`
  const explicacoes = montarPeriodos(dias).flatMap((periodo) => explicarPeriodo(periodo) ?? [])
  return [
    `${quantos} ${quando}. Da disponibilização ao vencimento, ${verbo}: ${juntar(partes)}.`,
    ...explicacoes,
  ].join(' ')
}
