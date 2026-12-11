/**
 * Datas sem hora no formato ISO 8601 AAAA-MM-DD, como chegam das APIs. As contas usam meia-noite UTC para
 * não sofrer com horário de verão nem com o fuso do navegador.
 */
export type DataIso = string

const FORMATO_ISO = /^(\d{4})-(\d{2})-(\d{2})$/
const UM_DIA_EM_MS = 86_400_000

const DIAS_DA_SEMANA = ['dom', 'seg', 'ter', 'qua', 'qui', 'sex', 'sáb'] as const
const MESES = [
  'janeiro',
  'fevereiro',
  'março',
  'abril',
  'maio',
  'junho',
  'julho',
  'agosto',
  'setembro',
  'outubro',
  'novembro',
  'dezembro',
] as const

export function paraDate(data: DataIso): Date {
  const partes = FORMATO_ISO.exec(data)
  if (!partes) {
    throw new Error(`Data fora do formato AAAA-MM-DD: ${data}`)
  }
  const [, ano, mes, dia] = partes
  return new Date(Date.UTC(Number(ano), Number(mes) - 1, Number(dia)))
}

export function paraIso(data: Date): DataIso {
  return data.toISOString().slice(0, 10)
}

export function somarDias(data: DataIso, dias: number): DataIso {
  return paraIso(new Date(paraDate(data).getTime() + dias * UM_DIA_EM_MS))
}

/** Dias corridos de `de` até `ate`, negativo se `ate` vem antes. */
export function diasEntre(de: DataIso, ate: DataIso): number {
  return Math.round((paraDate(ate).getTime() - paraDate(de).getTime()) / UM_DIA_EM_MS)
}

export function formatarData(data: DataIso): string {
  const [ano, mes, dia] = data.split('-')
  return `${dia ?? ''}/${mes ?? ''}/${ano ?? ''}`
}

export function formatarDiaEMes(data: DataIso): string {
  return formatarData(data).slice(0, 5)
}

export function diaDaSemana(data: DataIso): string {
  return DIAS_DA_SEMANA[paraDate(data).getUTCDay()] ?? ''
}

/** Ex.: 16 de dezembro de 2026. */
export function dataPorExtenso(data: DataIso): string {
  const d = paraDate(data)
  return `${d.getUTCDate()} de ${MESES[d.getUTCMonth()] ?? ''} de ${d.getUTCFullYear()}`
}

/** Ex.: dezembro de 2026. */
export function mesPorExtenso(data: DataIso): string {
  const d = paraDate(data)
  return `${MESES[d.getUTCMonth()] ?? ''} de ${d.getUTCFullYear()}`
}

export const CABECALHO_DA_SEMANA = DIAS_DA_SEMANA

/** O dia de hoje no fuso informado, independente do fuso do navegador. */
export function hojeNoFuso(fuso: string, agora: Date = new Date()): DataIso {
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: fuso,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).format(agora)
}
