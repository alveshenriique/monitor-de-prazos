import { describe, expect, it } from 'vitest'
import { PRAZO_NO_RECESSO, prazoPertoDoRecesso } from '../test/prazos'
import {
  contarMotivos,
  montarDiasDoPrazo,
  montarMeses,
  montarPeriodos,
  resumirPrazo,
  rotuloDoPeriodo,
  type DatasDoPrazo,
} from './calendario'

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

describe('períodos fora da contagem', () => {
  it('junta o recesso, com os fins de semana e feriados do meio, numa faixa só', () => {
    const [recesso, ...outros] = montarPeriodos(montarDiasDoPrazo(PRAZO_NO_RECESSO))

    expect(outros).toEqual([])
    expect(recesso).toMatchObject({
      inicio: '2026-12-22',
      fim: '2027-01-20',
      motivo: 'RECESSO',
      nome: 'Recesso forense',
      quantidade: 30,
    })
  })

  // CPC, art. 220: o rótulo usa o recesso legal, e não o primeiro dia desenhado na faixa.
  it.each([
    {
      caso: 'início do recesso num domingo e publicação no dia seguinte, caso C13',
      datas: {
        dataDisponibilizacao: '2026-12-18',
        dataPublicacao: '2026-12-21',
        inicioContagem: '2027-01-21',
        vencimento: '2027-01-27',
        diasUteis: 5,
      },
      faixaComecaEm: '2026-12-22',
    },
    {
      caso: 'publicação no próprio 20 de dezembro, uma segunda-feira',
      datas: {
        dataDisponibilizacao: '2027-12-17',
        dataPublicacao: '2027-12-20',
        inicioContagem: '2028-01-21',
        vencimento: '2028-01-21',
        diasUteis: 1,
      },
      faixaComecaEm: '2027-12-21',
    },
    {
      caso: 'disponibilização dentro do recesso, caso C14',
      datas: {
        dataDisponibilizacao: '2026-12-22',
        dataPublicacao: '2026-12-23',
        inicioContagem: '2027-01-21',
        vencimento: '2027-01-27',
        diasUteis: 5,
      },
      faixaComecaEm: '2026-12-24',
    },
    {
      caso: 'prazo inteiro em janeiro, com o recesso começado no ano anterior',
      datas: {
        dataDisponibilizacao: '2027-01-05',
        dataPublicacao: '2027-01-06',
        inicioContagem: '2027-01-21',
        vencimento: '2027-01-21',
        diasUteis: 1,
      },
      faixaComecaEm: '2027-01-07',
    },
  ])('rotula o recesso de 20/12 a 20/01 com $caso', ({ datas, faixaComecaEm }) => {
    const periodos = montarPeriodos(montarDiasDoPrazo(prazoPertoDoRecesso(datas)))

    expect(periodos).toHaveLength(1)
    expect(periodos[0]?.inicio).toBe(faixaComecaEm)
    expect(periodos[0]?.fim.slice(5)).toBe('01-20')
    expect(periodos.map(rotuloDoPeriodo)).toEqual(['Recesso forense, 20/12 a 20/01'])
  })

  it('rotula outros motivos com o primeiro e o último dia da faixa', () => {
    const periodos = montarPeriodos(
      montarDiasDoPrazo({
        dataDisponibilizacao: '2026-04-06',
        dataPublicacao: '2026-04-07',
        inicioContagem: '2026-04-13',
        vencimento: '2026-04-13',
        diasDesconsiderados: [
          { data: '2026-04-08', motivo: 'SUSPENSAO_DE_PRAZO', descricao: 'Portaria' },
          { data: '2026-04-09', motivo: 'SUSPENSAO_DE_PRAZO', descricao: 'Portaria' },
          { data: '2026-04-10', motivo: 'SUSPENSAO_DE_PRAZO', descricao: 'Portaria' },
          { data: '2026-04-11', motivo: 'FIM_DE_SEMANA', descricao: 'Sábado' },
          { data: '2026-04-12', motivo: 'FIM_DE_SEMANA', descricao: 'Domingo' },
        ],
      }),
    )

    expect(periodos.map(rotuloDoPeriodo)).toEqual(['Suspensão de prazo, 08/04 a 12/04'])
  })

  it('não forma período com fim de semana sozinho nem com menos de três dias', () => {
    expect(montarPeriodos(montarDiasDoPrazo(PRAZO_COM_SUSPENSAO))).toEqual([])
  })
})

describe('frase que resume o prazo', () => {
  it('conta os dias úteis e agrupa os dias que não contaram, do maior motivo ao menor', () => {
    expect(resumirPrazo(montarDiasDoPrazo(PRAZO_NO_RECESSO))).toBe(
      '5 dias úteis contados entre 21/01 e 27/01. Da disponibilização ao vencimento, 34 dias não ' +
        'contaram: 20 de recesso, 12 de fim de semana e 2 feriados. Dentro do recesso, Natal e ' +
        'Confraternização Universal contam como feriados e 8 dias como fim de semana.',
    )
  })

  it('explica o feriado e os fins de semana dentro do recesso, no singular', () => {
    const frase = resumirPrazo(
      montarDiasDoPrazo(
        prazoPertoDoRecesso({
          dataDisponibilizacao: '2027-01-05',
          dataPublicacao: '2027-01-06',
          inicioContagem: '2027-01-21',
          vencimento: '2027-01-21',
          diasUteis: 1,
        }),
      ),
    )

    expect(frase).toBe(
      '1 dia útil contado em 21/01. Da disponibilização ao vencimento, 14 dias não contaram: ' +
        '10 de recesso e 4 de fim de semana. Dentro do recesso, 4 dias contam como fim de semana.',
    )
  })

  it('usa o singular e avisa quando nenhum dia deixou de contar', () => {
    expect(
      resumirPrazo(
        montarDiasDoPrazo({
          dataDisponibilizacao: '2026-04-06',
          dataPublicacao: '2026-04-07',
          inicioContagem: '2026-04-08',
          vencimento: '2026-04-08',
          diasDesconsiderados: [],
        }),
      ),
    ).toBe('1 dia útil contado em 08/04. Nenhum dia deixou de contar.')
  })

  it('escreve a suspensão de prazo pelo nome', () => {
    expect(resumirPrazo(montarDiasDoPrazo(PRAZO_COM_SUSPENSAO))).toBe(
      '5 dias úteis contados entre 10/04 e 16/04. Da disponibilização ao vencimento, 4 dias não ' +
        'contaram: 2 de suspensão de prazo e 2 de fim de semana.',
    )
  })
})
