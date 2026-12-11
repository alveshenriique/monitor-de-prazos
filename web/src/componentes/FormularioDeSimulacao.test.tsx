import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { numeroValido } from '../dominio/cnj'
import { renderizarComConsultas, respostaJson } from '../test/renderizar'
import { FormularioDeSimulacao } from './FormularioDeSimulacao'

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/

describe('formulário Simular publicação', () => {
  const fetch = vi.fn<typeof globalThis.fetch>()

  beforeEach(() => {
    vi.stubGlobal('fetch', fetch)
  })

  it('gera um número CNJ válido com o botão', async () => {
    renderizarComConsultas(<FormularioDeSimulacao hoje="2026-12-10" />)

    await userEvent.click(screen.getByRole('button', { name: 'Gerar número válido' }))

    const numero = screen.getByLabelText<HTMLInputElement>('Número do processo').value
    expect(numeroValido(numero)).toBe(true)
    expect(numero).toContain('.2026.8.26.')
  })

  it('mostra o Problem Details de número inválido junto do campo', async () => {
    fetch.mockResolvedValue(
      respostaJson(
        {
          type: 'urn:monitor-de-prazos:problema:numero-processo-invalido',
          title: 'Regra de negócio violada',
          status: 422,
          detail: 'O dígito verificador do número 0001234-04.2026.8.26.0100 não confere.',
          instance: '/api/publicacoes',
        },
        422,
      ),
    )
    renderizarComConsultas(<FormularioDeSimulacao hoje="2026-12-10" />)

    await userEvent.type(screen.getByLabelText('Número do processo'), '0001234-04.2026.8.26.0100')
    await userEvent.click(screen.getByRole('button', { name: 'Registrar publicação' }))

    const campo = screen.getByLabelText('Número do processo')
    await waitFor(() => {
      expect(campo).toHaveAttribute('aria-invalid', 'true')
    })
    expect(campo).toHaveAccessibleDescription(
      'O dígito verificador do número 0001234-04.2026.8.26.0100 não confere.',
    )
    expect(screen.getByRole('alert')).toHaveTextContent('Não foi possível registrar a publicação')
    expect(screen.getByRole('alert')).not.toHaveTextContent('Regra de negócio violada')
    expect(screen.getByRole('alert')).toHaveTextContent('Corrija os campos marcados')

    const [url, init] = fetch.mock.calls[0] ?? []
    expect(url).toBe('http://localhost:8081/api/publicacoes')
    const cabecalhos = new Headers(init?.headers)
    expect(cabecalhos.get('Idempotency-Key')).toMatch(UUID)
    expect(JSON.parse(init?.body as string)).toEqual({
      numeroProcesso: '0001234-04.2026.8.26.0100',
      dataDisponibilizacao: '2026-12-10',
      prazoEmDias: 15,
    })
  })

  it('distribui os erros de cada campo da lista erros do Problem Details', async () => {
    fetch.mockResolvedValue(
      respostaJson(
        {
          type: 'urn:monitor-de-prazos:problema:dados-invalidos',
          title: 'Dados inválidos',
          status: 400,
          detail: 'Um ou mais campos do corpo são inválidos.',
          erros: [{ campo: 'prazoEmDias', mensagem: 'deve ser maior que ou igual à 1' }],
        },
        400,
      ),
    )
    renderizarComConsultas(<FormularioDeSimulacao hoje="2026-12-10" />)

    await userEvent.clear(screen.getByLabelText('Prazo em dias úteis'))
    await userEvent.type(screen.getByLabelText('Prazo em dias úteis'), '0')
    await userEvent.click(screen.getByRole('button', { name: 'Registrar publicação' }))

    await waitFor(() => {
      expect(screen.getByLabelText('Prazo em dias úteis')).toHaveAccessibleDescription(
        'deve ser maior que ou igual à 1',
      )
    })
    expect(screen.getByLabelText('Número do processo')).toHaveAttribute('aria-invalid', 'false')
  })

  it('explica quando o prazos-service está fora do ar e reusa a chave no reenvio', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'))
    renderizarComConsultas(<FormularioDeSimulacao hoje="2026-12-10" />)

    await userEvent.click(screen.getByRole('button', { name: 'Gerar número válido' }))
    await userEvent.click(screen.getByRole('button', { name: 'Registrar publicação' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Sem conexão com o prazos-service')

    await userEvent.click(screen.getByRole('button', { name: 'Registrar publicação' }))
    await waitFor(() => {
      expect(fetch).toHaveBeenCalledTimes(2)
    })
    const chaves = fetch.mock.calls.map(([, init]) =>
      new Headers(init?.headers).get('Idempotency-Key'),
    )
    expect(chaves[0]).toBe(chaves[1])
  })

  it('confirma o registro com o vencimento calculado', async () => {
    fetch.mockResolvedValue(
      respostaJson(
        {
          id: '8bdd13de-304f-4526-a5f0-f3027b6aa90a',
          numeroProcesso: '0001234-03.2026.8.26.0100',
          dataDisponibilizacao: '2026-04-06',
          dataPublicacao: '2026-04-07',
          inicioContagem: '2026-04-08',
          vencimento: '2026-04-14',
          diasUteis: 5,
          diasDesconsiderados: [],
          registradoEm: '2026-04-06T12:00:00Z',
        },
        201,
      ),
    )
    renderizarComConsultas(<FormularioDeSimulacao hoje="2026-04-06" />)

    await userEvent.type(screen.getByLabelText('Número do processo'), '0001234-03.2026.8.26.0100')
    await userEvent.click(screen.getByRole('button', { name: 'Registrar publicação' }))

    expect(await screen.findByRole('status')).toHaveTextContent('vence em 14/04/2026')
  })
})
