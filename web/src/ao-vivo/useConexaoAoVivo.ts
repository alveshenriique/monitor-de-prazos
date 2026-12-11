import { useEffect, useEffectEvent, useState } from 'react'
import type { PrazoMonitorado } from '../api/tipos'

export type EstadoDaConexao = 'conectado' | 'reconectando' | 'desconectado'

export const EVENTO_PRAZO_MONITORADO = 'prazo-monitorado'

/** Erros seguidos, sem nenhuma conexão aberta, até o painel mostrar a conexão como desconectada. */
const ERROS_ATE_DESCONECTADO = 3
/** Espera antes de abrir uma conexão nova quando o navegador desiste da atual. */
const ESPERA_PARA_REABRIR_MS = 5_000

interface Opcoes {
  endereco: string
  /** Chamado a cada prazo novo recebido pelo stream. */
  aoReceber: (prazo: PrazoMonitorado) => void
  /**
   * Chamado sempre que a conexão abre. Eventos enviados enquanto o painel estava sem conexão não voltam,
   * então quem usa o hook busca a lista de novo.
   */
  aoConectar: () => void
}

/**
 * Mantém uma conexão Server-Sent Events com o notificacao-service. O EventSource reconecta sozinho depois
 * de uma queda de rede; se o navegador desistir da conexão, o hook abre outra depois de alguns segundos.
 */
export function useConexaoAoVivo({ endereco, aoReceber, aoConectar }: Opcoes) {
  const [estado, setEstado] = useState<EstadoDaConexao>('reconectando')
  const [jaConectou, setJaConectou] = useState(false)

  const receber = useEffectEvent((evento: MessageEvent<string>) => {
    try {
      aoReceber(JSON.parse(evento.data) as PrazoMonitorado)
    } catch {
      // Um evento ilegível é ignorado; a lista completa chega na próxima reconexão.
    }
  })
  const conectou = useEffectEvent(() => {
    aoConectar()
  })

  useEffect(() => {
    let fonte: EventSource | null = null
    let reabertura: ReturnType<typeof setTimeout> | undefined
    let errosSeguidos = 0

    const abrir = () => {
      const atual = new EventSource(endereco)
      fonte = atual
      atual.onopen = () => {
        errosSeguidos = 0
        setEstado('conectado')
        setJaConectou(true)
        conectou()
      }
      atual.addEventListener(EVENTO_PRAZO_MONITORADO, (evento: MessageEvent<string>) => {
        receber(evento)
      })
      atual.onerror = () => {
        errosSeguidos++
        if (atual.readyState === EventSource.CLOSED) {
          setEstado('desconectado')
          atual.close()
          reabertura = setTimeout(abrir, ESPERA_PARA_REABRIR_MS)
        } else {
          setEstado(errosSeguidos >= ERROS_ATE_DESCONECTADO ? 'desconectado' : 'reconectando')
        }
      }
    }

    abrir()
    return () => {
      clearTimeout(reabertura)
      fonte?.close()
    }
  }, [endereco])

  return { estado, jaConectou }
}
