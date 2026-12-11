import {
  keepPreviousData,
  useMutation,
  useQuery,
  type Query,
  type QueryClient,
} from '@tanstack/react-query'
import { URGENCIAS, type Urgencia } from '../dominio/urgencia'
import {
  buscarPrazo,
  contarPrazos,
  listarPrazosMonitorados,
  registrarPublicacao,
  TAMANHO_DA_PAGINA,
} from './cliente'
import type { FiltroDaLista, NovaPublicacao, Pagina, PrazoMonitorado } from './tipos'

export const chaves = {
  monitorados: ['prazos-monitorados'] as const,
  lista: (filtro: FiltroDaLista) => ['prazos-monitorados', 'lista', filtro] as const,
  resumo: ['prazos-monitorados', 'resumo'] as const,
  prazo: (id: string) => ['prazos', id] as const,
}

export function usePrazosMonitorados(filtro: FiltroDaLista) {
  return useQuery({
    queryKey: chaves.lista(filtro),
    queryFn: () => listarPrazosMonitorados(filtro),
    placeholderData: keepPreviousData,
  })
}

export type ResumoPorUrgencia = Record<Urgencia, number>

export function useResumoPorUrgencia() {
  return useQuery({
    queryKey: chaves.resumo,
    queryFn: async (): Promise<ResumoPorUrgencia> => {
      const contagens = await Promise.all(URGENCIAS.map((urgencia) => contarPrazos(urgencia)))
      return Object.fromEntries(
        URGENCIAS.map((urgencia, i) => [urgencia, contagens[i] ?? 0]),
      ) as ResumoPorUrgencia
    },
  })
}

export function usePrazo(id: string | null) {
  return useQuery({
    queryKey: chaves.prazo(id ?? ''),
    queryFn: () => buscarPrazo(id ?? ''),
    enabled: id !== null,
  })
}

export function useRegistrarPublicacao() {
  return useMutation({
    mutationFn: ({ publicacao, chave }: { publicacao: NovaPublicacao; chave: string }) =>
      registrarPublicacao(publicacao, chave),
  })
}

function digitos(texto: string): string {
  return texto.replace(/\D/g, '')
}

/** O prazo entra nesta lista com o filtro dela, do mesmo jeito que o notificacao-service filtra. */
export function correspondeAoFiltro(prazo: PrazoMonitorado, filtro: FiltroDaLista): boolean {
  const urgenciaOk = filtro.urgencia === null || filtro.urgencia === prazo.urgencia
  const processoOk = digitos(prazo.numeroProcesso).includes(digitos(filtro.processo))
  return urgenciaOk && processoOk
}

function antes(a: PrazoMonitorado, b: PrazoMonitorado): number {
  return a.vencimento.localeCompare(b.vencimento) || a.prazoId.localeCompare(b.prazoId)
}

/**
 * Coloca um prazo novo na página em cache, na posição do vencimento. Se ele pertence a outra página, só o
 * total muda; a página certa recebe o prazo quando for buscada.
 */
export function inserirNaPagina(
  pagina: Pagina<PrazoMonitorado>,
  prazo: PrazoMonitorado,
  filtro: FiltroDaLista,
): Pagina<PrazoMonitorado> {
  if (
    !correspondeAoFiltro(prazo, filtro) ||
    pagina.itens.some((i) => i.prazoId === prazo.prazoId)
  ) {
    return pagina
  }
  const totalItens = pagina.totalItens + 1
  const totalPaginas = Math.ceil(totalItens / pagina.tamanho)
  const primeiro = pagina.itens[0]
  const ultimo = pagina.itens.at(-1)
  const ehUltimaPagina = pagina.pagina >= pagina.totalPaginas - 1
  const antesDaPagina = pagina.pagina > 0 && primeiro !== undefined && antes(prazo, primeiro) < 0
  const depoisDaPagina = !ehUltimaPagina && ultimo !== undefined && antes(prazo, ultimo) > 0
  if (antesDaPagina || depoisDaPagina) {
    return { ...pagina, totalItens, totalPaginas }
  }
  return { ...pagina, itens: [...pagina.itens, prazo].sort(antes), totalItens, totalPaginas }
}

/**
 * Atualiza as listas em cache com o prazo recebido ao vivo e pede um resumo novo.
 *
 * Uma lista sem dados ou com uma busca em andamento pode ter lido o banco antes deste prazo, e a resposta
 * dessa busca apagaria a inserção. Como o SSE só envia depois do commit, essas listas são buscadas de novo,
 * cancelando a busca antiga.
 */
export function receberPrazoAoVivo(cliente: QueryClient, prazo: PrazoMonitorado): void {
  const listas = [...chaves.monitorados, 'lista']
  for (const [chave, pagina] of cliente.getQueriesData<Pagina<PrazoMonitorado>>({
    queryKey: listas,
  })) {
    const filtro = chave[2] as FiltroDaLista | undefined
    if (pagina && filtro) {
      cliente.setQueryData(chave, inserirNaPagina(pagina, prazo, filtro))
    }
  }
  const desatualizadas = new Set(
    cliente
      .getQueryCache()
      .findAll({ queryKey: listas })
      .filter(
        (consulta) =>
          consulta.state.fetchStatus === 'fetching' || consulta.state.data === undefined,
      ),
  )
  if (desatualizadas.size > 0) {
    const filtro = {
      queryKey: listas,
      predicate: (consulta: Query) => desatualizadas.has(consulta),
    }
    void cliente.cancelQueries(filtro).then(() => cliente.invalidateQueries(filtro))
  }
  void cliente.invalidateQueries({ queryKey: chaves.resumo })
}

export { TAMANHO_DA_PAGINA }
