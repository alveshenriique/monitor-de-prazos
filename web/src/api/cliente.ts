import { config } from '../config'
import type { Urgencia } from '../dominio/urgencia'
import type {
  FiltroDaLista,
  NovaPublicacao,
  Pagina,
  Prazo,
  PrazoMonitorado,
  ProblemDetails,
} from './tipos'

export const TAMANHO_DA_PAGINA = 25

const PREFIXO_DO_PROBLEMA = 'urn:monitor-de-prazos:problema:'

/** Falha numa chamada às APIs, com o Problem Details quando o serviço respondeu. */
export class ErroDeApi extends Error {
  readonly status: number
  readonly problema: ProblemDetails | null

  constructor(status: number, problema: ProblemDetails | null, mensagem: string) {
    super(mensagem)
    this.name = 'ErroDeApi'
    this.status = status
    this.problema = problema
  }

  /** O código depois do prefixo da URN, como numero-processo-invalido. */
  get codigo(): string | null {
    const tipo = this.problema?.type
    return tipo?.startsWith(PREFIXO_DO_PROBLEMA) ? tipo.slice(PREFIXO_DO_PROBLEMA.length) : null
  }
}

async function lerProblema(resposta: Response): Promise<ProblemDetails | null> {
  try {
    return (await resposta.json()) as ProblemDetails
  } catch {
    return null
  }
}

async function requisitar<T>(url: string, init?: RequestInit): Promise<T> {
  let resposta: Response
  try {
    resposta = await fetch(url, init)
  } catch {
    throw new ErroDeApi(
      0,
      null,
      'Não foi possível falar com o servidor. Confira se os serviços estão no ar e tente de novo.',
    )
  }
  if (!resposta.ok) {
    const problema = await lerProblema(resposta)
    throw new ErroDeApi(
      resposta.status,
      problema,
      problema?.detail ?? `O servidor respondeu com o status ${resposta.status}.`,
    )
  }
  return (await resposta.json()) as T
}

export function listarPrazosMonitorados(filtro: FiltroDaLista): Promise<Pagina<PrazoMonitorado>> {
  const parametros = new URLSearchParams({
    pagina: String(filtro.pagina),
    tamanho: String(TAMANHO_DA_PAGINA),
  })
  if (filtro.urgencia) parametros.set('urgencia', filtro.urgencia)
  if (filtro.processo.trim()) parametros.set('processo', filtro.processo.trim())
  return requisitar(`${config.apiNotificacao}/api/prazos-monitorados?${parametros.toString()}`)
}

export async function contarPrazos(urgencia: Urgencia): Promise<number> {
  const pagina = await requisitar<Pagina<PrazoMonitorado>>(
    `${config.apiNotificacao}/api/prazos-monitorados?tamanho=1&urgencia=${urgencia}`,
  )
  return pagina.totalItens
}

export function buscarPrazo(id: string): Promise<Prazo> {
  return requisitar(`${config.apiPrazos}/api/prazos/${encodeURIComponent(id)}`)
}

export function registrarPublicacao(
  publicacao: NovaPublicacao,
  chaveDeIdempotencia: string,
): Promise<Prazo> {
  return requisitar(`${config.apiPrazos}/api/publicacoes`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Idempotency-Key': chaveDeIdempotencia },
    body: JSON.stringify(publicacao),
  })
}

export function enderecoDoStream(): string {
  return `${config.apiNotificacao}/api/stream/prazos`
}
