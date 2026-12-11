import type { DiaDesconsiderado } from '../dominio/calendario'
import type { DataIso } from '../dominio/datas'
import type { Urgencia } from '../dominio/urgencia'

/** Item de GET /api/prazos-monitorados e corpo do evento SSE prazo-monitorado, no notificacao-service. */
export interface PrazoMonitorado {
  prazoId: string
  numeroProcesso: string
  dataPublicacao: DataIso
  inicioContagem: DataIso
  vencimento: DataIso
  diasUteis: number
  diasDesconsiderados: DiaDesconsiderado[]
  urgencia: Urgencia
  diasCorridosAteVencimento: number
}

export interface Pagina<T> {
  itens: T[]
  pagina: number
  tamanho: number
  totalItens: number
  totalPaginas: number
}

/** GET /api/prazos/{id} e resposta de POST /api/publicacoes, no prazos-service. */
export interface Prazo {
  id: string
  numeroProcesso: string
  dataDisponibilizacao: DataIso
  dataPublicacao: DataIso
  inicioContagem: DataIso
  vencimento: DataIso
  diasUteis: number
  diasDesconsiderados: DiaDesconsiderado[]
  registradoEm: string
}

export interface NovaPublicacao {
  numeroProcesso: string
  dataDisponibilizacao: DataIso
  prazoEmDias: number
}

export interface ErroDeCampo {
  campo: string
  mensagem: string
}

/** Problem Details da RFC 9457, como os dois serviços respondem. */
export interface ProblemDetails {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  erros?: ErroDeCampo[]
}

export interface FiltroDaLista {
  urgencia: Urgencia | null
  processo: string
  pagina: number
}
