import type { DataIso } from './datas'

/**
 * Recesso forense de 20 de dezembro a 20 de janeiro, inclusive, pelo CPC, art. 220. É a mesma regra do
 * CalendarioForense do prazos-service, descrita em docs/REGRAS-DE-PRAZO.md, seção 6.
 */
const INICIO = '12-20'
const FIM = '01-20'

export interface PeriodoLegal {
  inicio: DataIso
  fim: DataIso
}

/** O recesso que contém a data, ou `null` se a data está fora dele. */
export function recessoQueContem(data: DataIso): PeriodoLegal | null {
  const ano = Number(data.slice(0, 4))
  const mesEDia = data.slice(5)
  if (mesEDia >= INICIO) {
    return { inicio: `${ano}-${INICIO}`, fim: `${ano + 1}-${FIM}` }
  }
  if (mesEDia <= FIM) {
    return { inicio: `${ano - 1}-${INICIO}`, fim: `${ano}-${FIM}` }
  }
  return null
}
