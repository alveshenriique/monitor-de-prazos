import { render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import type { Prazo } from '../api/tipos'
import { CalendarioDoPrazo } from './CalendarioDoPrazo'

/** Prazo de 5 dias úteis disponibilizado em 18 de dezembro de 2026, que atravessa o recesso. */
const PRAZO_NO_RECESSO: Prazo = {
  id: '10b7b040-b431-45dd-9022-e8616b0514b1',
  numeroProcesso: '0001234-03.2026.8.26.0100',
  dataDisponibilizacao: '2026-12-18',
  dataPublicacao: '2026-12-21',
  inicioContagem: '2027-01-21',
  vencimento: '2027-01-27',
  diasUteis: 5,
  registradoEm: '2026-12-18T12:00:00Z',
  diasDesconsiderados: [
    { data: '2026-12-19', motivo: 'FIM_DE_SEMANA', descricao: 'Sábado' },
    { data: '2026-12-20', motivo: 'FIM_DE_SEMANA', descricao: 'Domingo' },
    ...Array.from({ length: 30 }, (_, i) => {
      const data = new Date(Date.UTC(2026, 11, 22 + i)).toISOString().slice(0, 10)
      const diaDaSemana = new Date(`${data}T00:00:00Z`).getUTCDay()
      if (data === '2026-12-25') {
        return { data, motivo: 'FERIADO_NACIONAL', descricao: 'Natal' }
      }
      if (data === '2027-01-01') {
        return { data, motivo: 'FERIADO_NACIONAL', descricao: 'Confraternização Universal' }
      }
      if (diaDaSemana === 0 || diaDaSemana === 6) {
        return {
          data,
          motivo: 'FIM_DE_SEMANA',
          descricao: diaDaSemana === 0 ? 'Domingo' : 'Sábado',
        }
      }
      return { data, motivo: 'RECESSO', descricao: 'Recesso forense' }
    }),
    { data: '2027-01-23', motivo: 'FIM_DE_SEMANA', descricao: 'Sábado' },
    { data: '2027-01-24', motivo: 'FIM_DE_SEMANA', descricao: 'Domingo' },
  ],
}

function celula(nome: RegExp) {
  return screen.getByRole('cell', { name: nome })
}

describe('calendário do detalhe', () => {
  it('mostra os dois meses que o prazo atravessa', () => {
    render(<CalendarioDoPrazo prazo={PRAZO_NO_RECESSO} />)

    expect(screen.getByRole('table', { name: 'dezembro de 2026' })).toBeInTheDocument()
    expect(screen.getByRole('table', { name: 'janeiro de 2027' })).toBeInTheDocument()
  })

  it('marca a disponibilização, a publicação e cada dia desconsiderado com o motivo', () => {
    render(<CalendarioDoPrazo prazo={PRAZO_NO_RECESSO} />)

    expect(celula(/^18 de dezembro de 2026: disponibilização no DJe$/)).toHaveTextContent('DJe')
    expect(celula(/^21 de dezembro de 2026: publicação, fora da contagem$/)).toBeInTheDocument()
    expect(celula(/^22 de dezembro de 2026: não contado, recesso forense/)).toHaveTextContent(
      'Recesso',
    )
    expect(
      celula(/^25 de dezembro de 2026: não contado, feriado nacional: Natal$/),
    ).toHaveTextContent('Feriado')
    expect(
      celula(/^19 de dezembro de 2026: não contado, fim de semana: Sábado$/),
    ).toBeInTheDocument()
  })

  it('numera os dias contados do início ao vencimento', () => {
    render(<CalendarioDoPrazo prazo={PRAZO_NO_RECESSO} />)

    expect(celula(/^21 de janeiro de 2027: dia 1 do prazo, início da contagem$/)).toHaveTextContent(
      'Início',
    )
    expect(celula(/^26 de janeiro de 2027: dia 4 do prazo$/)).toBeInTheDocument()
    expect(celula(/^27 de janeiro de 2027: dia 5 do prazo, vencimento$/)).toHaveTextContent('Vence')
    expect(screen.queryByRole('cell', { name: /^28 de janeiro de 2027/ })).not.toBeInTheDocument()
  })

  it('resume na legenda quantos dias cada motivo tirou da contagem', () => {
    render(<CalendarioDoPrazo prazo={PRAZO_NO_RECESSO} />)

    const legenda = within(screen.getByLabelText('Legenda do calendário'))
    const quantidade = (nome: string) => legenda.getByText(nome).nextElementSibling?.textContent
    expect(quantidade('Dias contados')).toBe('5')
    expect(quantidade('Recesso forense')).toBe('20')
    expect(quantidade('Feriado nacional')).toBe('2')
    expect(quantidade('Fim de semana')).toBe('12')
  })
})
