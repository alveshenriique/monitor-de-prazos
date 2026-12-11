import { describe, expect, it } from 'vitest'
import { contarMotivos, montarDiasDoPrazo, montarMeses, type DatasDoPrazo } from './calendario'

/** Prazo de 5 dias úteis disponibilizado em 6 de abril de 2026, com suspensão em 8 e 9 de abril. */
const PRAZO_COM_SUSPENSAO: DatasDoPrazo = {
  dataDisponibilizacao: '2026-04-06',
  dataPublicacao: '2026-04-07',
  inicioContagem: '2026-04-10',
  vencimento: '2026-04-16',
  diasDesconsiderados: [
    { data: '2026-04-08', motivo: 'SUSPENSAO_DE_PRAZO', descricao: 'Portaria 12/2026 do TJSP' },
    { data: '2026-04-09', motivo: 'SUSPENSAO_DE_PRAZO', descricao: 'Portaria 12/2026 do TJSP' },
    { data: '2026-04-11', motivo: 'FIM_DE_SEMANA', descricao: 'Sábado' },
    { data: '2026-04-12', motivo: 'FIM_DE_SEMANA', descricao: 'Domingo' },
  ],
}

describe('dias do prazo', () => {
  it('marca disponibilização, publicação, dias desconsiderados e dias contados', () => {
    const dias = montarDiasDoPrazo(PRAZO_COM_SUSPENSAO)

    expect(dias.map((dia) => dia.tipo)).toEqual([
      'disponibilizacao',
      'publicacao',
      'desconsiderado',
      'desconsiderado',
      'contado',
      'desconsiderado',
      'desconsiderado',
      'contado',
      'contado',
      'contado',
      'contado',
    ])
    expect(dias.filter((dia) => dia.tipo === 'contado')).toEqual([
      { tipo: 'contado', data: '2026-04-10', ordem: 1, inicio: true, vencimento: false },
      { tipo: 'contado', data: '2026-04-13', ordem: 2, inicio: false, vencimento: false },
      { tipo: 'contado', data: '2026-04-14', ordem: 3, inicio: false, vencimento: false },
      { tipo: 'contado', data: '2026-04-15', ordem: 4, inicio: false, vencimento: false },
      { tipo: 'contado', data: '2026-04-16', ordem: 5, inicio: false, vencimento: true },
    ])
  })

  it('conta os dias tirados por cada motivo', () => {
    expect(contarMotivos(montarDiasDoPrazo(PRAZO_COM_SUSPENSAO))).toEqual([
      { motivo: 'SUSPENSAO_DE_PRAZO', nome: 'Suspensão de prazo', quantidade: 2 },
      { motivo: 'FIM_DE_SEMANA', nome: 'Fim de semana', quantidade: 2 },
    ])
  })

  it('monta os meses atravessados com semanas de domingo a sábado', () => {
    const meses = montarMeses(
      montarDiasDoPrazo({
        ...PRAZO_COM_SUSPENSAO,
        dataDisponibilizacao: '2026-03-30',
        diasDesconsiderados: [],
      }),
    )

    expect(meses.map((mes) => mes.titulo)).toEqual(['março de 2026', 'abril de 2026'])
    const abril = meses[1]
    expect(abril?.semanas[0]?.slice(0, 3)).toEqual([null, null, null])
    expect(abril?.semanas[0]?.[3]?.data).toBe('2026-04-01')
    expect(abril?.semanas.every((semana) => semana.length === 7)).toBe(true)
    expect(
      abril?.semanas.flat().find((celula) => celula?.data === '2026-04-20')?.doPrazo,
    ).toBeNull()
  })
})
