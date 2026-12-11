import {
  CABECALHO_DA_SEMANA,
  diasEntre,
  mesPorExtenso,
  paraDate,
  somarDias,
  type DataIso,
} from './datas'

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
  /** Texto curto dentro da célula do calendário. Vazio no fim de semana, que a coluna já mostra. */
  rotulo: string
}

/** Sem rótulo próprio, o dia mostra a descrição que veio da API, como Sábado ou Domingo. */
export const MOTIVOS: Record<string, DescricaoDoMotivo> = {
  FIM_DE_SEMANA: { nome: 'Fim de semana', rotulo: '' },
  FERIADO_NACIONAL: { nome: 'Feriado nacional', rotulo: 'Feriado' },
  FERIADO_FORENSE: { nome: 'Feriado forense', rotulo: 'Feriado' },
  RECESSO: { nome: 'Recesso forense', rotulo: 'Recesso' },
  SUSPENSAO_DE_PRAZO: { nome: 'Suspensão de prazo', rotulo: 'Suspenso' },
  EXPEDIENTE_ALTERADO: { nome: 'Expediente alterado', rotulo: 'Expediente' },
}

/** Motivos novos do prazos-service aparecem pelo próprio código até o painel conhecê-los. */
export function descreverMotivo(motivo: string): DescricaoDoMotivo {
  return MOTIVOS[motivo] ?? { nome: motivo, rotulo: motivo }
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
