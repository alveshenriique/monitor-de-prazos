import { render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { PRAZO_NO_RECESSO } from '../test/prazos'
import { CalendarioDoPrazo } from './CalendarioDoPrazo'

function celula(nome: RegExp) {
  return screen.getByRole('cell', { name: nome })
}

describe('calendário do detalhe', () => {
  it('mostra os dois meses que o prazo atravessa', () => {
    render(<CalendarioDoPrazo prazo={PRAZO_NO_RECESSO} />)

    expect(screen.getByRole('table', { name: 'dezembro de 2026' })).toBeInTheDocument()
    expect(screen.getByRole('table', { name: 'janeiro de 2027' })).toBeInTheDocument()
  })

  it('descreve cada dia fora da contagem com o motivo, para o leitor de tela e no tooltip', () => {
    render(<CalendarioDoPrazo prazo={PRAZO_NO_RECESSO} />)

    expect(celula(/^18 de dezembro de 2026: disponibilização no DJe$/)).toHaveTextContent('DJe')
    expect(celula(/^21 de dezembro de 2026: publicação, fora da contagem$/)).toHaveTextContent(
      'publ.',
    )
    const natal = celula(/^25 de dezembro de 2026: não contado, feriado nacional: Natal$/)
    expect(natal).toHaveAttribute(
      'title',
      '25 de dezembro de 2026: não contado, feriado nacional: Natal',
    )
    expect(
      celula(/^19 de dezembro de 2026: não contado, fim de semana: Sábado$/),
    ).toBeInTheDocument()
  })

  it('mostra o recesso como uma faixa com rótulo único por mês, sem repetir o motivo em cada dia', () => {
    render(<CalendarioDoPrazo prazo={PRAZO_NO_RECESSO} />)

    const dezembro = within(screen.getByRole('table', { name: 'dezembro de 2026' }))
    const janeiro = within(screen.getByRole('table', { name: 'janeiro de 2027' }))
    expect(dezembro.getAllByText('Recesso forense, 20/12 a 20/01')).toHaveLength(1)
    expect(janeiro.getAllByText('Recesso forense, 20/12 a 20/01')).toHaveLength(1)

    const diaDoRecesso = celula(/^23 de dezembro de 2026: não contado, recesso forense/)
    expect(diaDoRecesso).toHaveAttribute('data-faixa', 'sim')
    expect(
      within(diaDoRecesso).queryByText(/recesso|rec\./i, { ignore: '.visualmente-oculto' }),
    ).toBeNull()
    const natal = celula(/^25 de dezembro de 2026: não contado, feriado nacional/)
    expect(natal).toHaveTextContent('fer.')
    expect(natal).toHaveAttribute('data-faixa', 'sim')
  })

  it('numera os dias contados do início ao vencimento e destaca o vencimento', () => {
    render(<CalendarioDoPrazo prazo={PRAZO_NO_RECESSO} />)

    expect(celula(/^21 de janeiro de 2027: dia 1 do prazo, início da contagem$/)).toHaveTextContent(
      '1',
    )
    expect(celula(/^26 de janeiro de 2027: dia 4 do prazo$/)).toHaveTextContent('4')
    const vencimento = celula(/^27 de janeiro de 2027: dia 5 do prazo, vencimento$/)
    expect(vencimento).toHaveAttribute('data-vencimento', 'true')
    expect(vencimento).toHaveTextContent('vence')
    expect(screen.queryByRole('cell', { name: /^28 de janeiro de 2027/ })).not.toBeInTheDocument()
  })

  it('mostra os fins de semana fora de um período sem rótulo, em cinza', () => {
    render(<CalendarioDoPrazo prazo={PRAZO_NO_RECESSO} />)

    const sabado = celula(/^23 de janeiro de 2027: não contado, fim de semana: Sábado$/)
    expect(sabado).not.toHaveAttribute('data-faixa')
    expect(sabado).toHaveAttribute('data-tipo', 'desconsiderado')
  })

  it('explica na legenda cada tipo de dia', () => {
    render(<CalendarioDoPrazo prazo={PRAZO_NO_RECESSO} />)

    const legenda = within(screen.getByRole('list', { name: 'Legenda do calendário' }))
    expect(legenda.getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      'Dia contado, com a ordem',
      'Vencimento',
      'Não conta',
      'Disponibilização e publicação',
    ])
  })
})
