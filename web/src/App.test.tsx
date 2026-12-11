import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Pagina, PrazoMonitorado } from './api/tipos'
import { App } from './App'
import { EventSourceFalso } from './test/EventSourceFalso'
import { renderizarComConsultas, respostaJson } from './test/renderizar'

function prazo(numeroProcesso: string, vencimento: string): PrazoMonitorado {
  return {
    prazoId: crypto.randomUUID(),
    numeroProcesso,
    dataPublicacao: '2099-01-05',
    inicioContagem: '2099-01-06',
    vencimento,
    diasUteis: 15,
    diasDesconsiderados: [],
    urgencia: 'NORMAL',
    diasCorridosAteVencimento: 999,
  }
}

function pagina(itens: PrazoMonitorado[]): Pagina<PrazoMonitorado> {
  return { itens, pagina: 0, tamanho: 25, totalItens: itens.length, totalPaginas: 1 }
}

const EXISTENTE_CEDO = prazo('0001234-03.2026.8.26.0100', '2099-02-01')
const EXISTENTE_TARDE = prazo('1002345-63.2025.5.02.0001', '2099-04-01')

function enderecoDe(url: string | URL | Request) {
  return url instanceof Request ? url.url : url.toString()
}

describe('lista ao vivo', () => {
  const fetch = vi.fn<typeof globalThis.fetch>()

  beforeEach(() => {
    EventSourceFalso.instancias = []
    vi.stubGlobal('EventSource', EventSourceFalso)
    vi.stubGlobal('fetch', fetch)
    fetch.mockImplementation((url) => {
      const endereco = enderecoDe(url)
      if (endereco.includes('/api/prazos/')) {
        return Promise.resolve(
          respostaJson({
            ...EXISTENTE_TARDE,
            id: EXISTENTE_TARDE.prazoId,
            dataDisponibilizacao: '2099-01-02',
            registradoEm: '2099-01-02T12:00:00Z',
          }),
        )
      }
      if (endereco.includes('tamanho=1&')) {
        return Promise.resolve(respostaJson({ ...pagina([]), totalItens: 2 }))
      }
      return Promise.resolve(respostaJson(pagina([EXISTENTE_CEDO, EXISTENTE_TARDE])))
    })
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  const linhas = () =>
    within(screen.getByRole('list', { name: 'Prazos em ordem de vencimento' })).getAllByRole(
      'listitem',
    )

  it('coloca o prazo recebido pelo SSE na lista, na ordem de vencimento e destacado', async () => {
    renderizarComConsultas(<App />)
    await screen.findByText(EXISTENTE_TARDE.numeroProcesso)
    const conexao = EventSourceFalso.ultima()
    expect(conexao.url).toBe('http://localhost:8082/api/stream/prazos')

    conexao.abrir()
    expect(await screen.findByText('Ao vivo')).toBeInTheDocument()
    const novo = prazo('0800012-61.2027.4.03.8100', '2099-03-01')
    conexao.emitir('prazo-monitorado', novo, crypto.randomUUID())

    const linhaNova = (await screen.findByText(novo.numeroProcesso)).closest('li')
    expect(linhaNova).toHaveTextContent('Novo')
    expect(linhaNova).toHaveAttribute('data-novo', 'true')
    expect(linhas().map((linha) => linha.textContent)).toEqual([
      expect.stringContaining(EXISTENTE_CEDO.numeroProcesso),
      expect.stringContaining(novo.numeroProcesso),
      expect.stringContaining(EXISTENTE_TARDE.numeroProcesso),
    ])
  })

  it('não perde o prazo que chega pelo SSE enquanto a lista ainda está sendo buscada', async () => {
    const novo = prazo('0800012-61.2027.4.03.8100', '2099-03-01')
    let entregarListaAntiga: (resposta: Response) => void = () => {}
    let buscasDaLista = 0
    fetch.mockImplementation((url) => {
      const endereco = enderecoDe(url)
      if (endereco.includes('tamanho=1&')) {
        return Promise.resolve(respostaJson({ ...pagina([]), totalItens: 3 }))
      }
      buscasDaLista++
      if (buscasDaLista === 1) {
        return new Promise<Response>((resolver) => {
          entregarListaAntiga = resolver
        })
      }
      return Promise.resolve(respostaJson(pagina([EXISTENTE_CEDO, novo, EXISTENTE_TARDE])))
    })
    renderizarComConsultas(<App />)
    await waitFor(() => {
      expect(buscasDaLista).toBe(1)
    })

    EventSourceFalso.ultima().emitir('prazo-monitorado', novo, crypto.randomUUID())
    entregarListaAntiga(respostaJson(pagina([EXISTENTE_CEDO, EXISTENTE_TARDE])))

    const linhaNova = (await screen.findByText(novo.numeroProcesso)).closest('li')
    expect(linhaNova).toHaveAttribute('data-novo', 'true')
    expect(linhas()).toHaveLength(3)
  })

  it('não perde o prazo que chega pelo SSE durante uma nova busca da lista', async () => {
    const novo = prazo('0800012-61.2027.4.03.8100', '2099-03-01')
    let entregarListaAntiga: (resposta: Response) => void = () => {}
    let buscasDaLista = 0
    fetch.mockImplementation((url) => {
      const endereco = enderecoDe(url)
      if (endereco.includes('tamanho=1&')) {
        return Promise.resolve(respostaJson({ ...pagina([]), totalItens: 3 }))
      }
      buscasDaLista++
      if (buscasDaLista === 2) {
        return new Promise<Response>((resolver) => {
          entregarListaAntiga = resolver
        })
      }
      const itens =
        buscasDaLista === 1
          ? [EXISTENTE_CEDO, EXISTENTE_TARDE]
          : [EXISTENTE_CEDO, novo, EXISTENTE_TARDE]
      return Promise.resolve(respostaJson(pagina(itens)))
    })
    renderizarComConsultas(<App />)
    await screen.findByText(EXISTENTE_CEDO.numeroProcesso)
    const conexao = EventSourceFalso.ultima()
    conexao.abrir()
    await waitFor(() => {
      expect(buscasDaLista).toBe(2)
    })

    conexao.emitir('prazo-monitorado', novo, crypto.randomUUID())
    entregarListaAntiga(respostaJson(pagina([EXISTENTE_CEDO, EXISTENTE_TARDE])))

    await waitFor(() => {
      expect(buscasDaLista).toBe(3)
    })
    expect(await screen.findByText(novo.numeroProcesso)).toBeInTheDocument()
    expect(linhas()).toHaveLength(3)
  })

  it('não repete um prazo que já está na lista', async () => {
    renderizarComConsultas(<App />)
    await screen.findByText(EXISTENTE_CEDO.numeroProcesso)

    EventSourceFalso.ultima().emitir('prazo-monitorado', EXISTENTE_CEDO, crypto.randomUUID())

    expect(screen.getAllByText(EXISTENTE_CEDO.numeroProcesso)).toHaveLength(1)
  })

  it('mostra a queda da conexão e busca a lista de novo ao reconectar', async () => {
    renderizarComConsultas(<App />)
    await screen.findByText(EXISTENTE_CEDO.numeroProcesso)
    const conexao = EventSourceFalso.ultima()
    conexao.abrir()
    await screen.findByText('Ao vivo')
    const buscasDaLista = () =>
      fetch.mock.calls.filter(([url]) => enderecoDe(url).includes('?pagina=')).length
    const antes = buscasDaLista()

    conexao.cair()
    expect(await screen.findByText('Reconectando')).toBeInTheDocument()
    conexao.abrir()

    await waitFor(() => {
      expect(buscasDaLista()).toBeGreaterThan(antes)
    })
    expect(screen.getByText('Ao vivo')).toBeInTheDocument()
  })

  it('abre o detalhe ao escolher um prazo', async () => {
    renderizarComConsultas(<App />)

    await userEvent.click(await screen.findByText(EXISTENTE_TARDE.numeroProcesso))

    const detalhe = screen.getByRole('dialog', { name: 'Detalhe do prazo' })
    expect(within(detalhe).getByText(EXISTENTE_TARDE.numeroProcesso)).toBeInTheDocument()
    expect(
      await within(detalhe).findByRole('list', { name: 'Linha do tempo do prazo' }),
    ).toHaveTextContent('02/01/2099')
    await userEvent.click(within(detalhe).getByRole('button', { name: 'Fechar' }))
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })
})
