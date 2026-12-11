import type { EstadoDaConexao } from '../ao-vivo/useConexaoAoVivo'
import estilos from './IndicadorAoVivo.module.css'

const TEXTO: Record<EstadoDaConexao, string> = {
  conectado: 'Ao vivo',
  reconectando: 'Reconectando',
  desconectado: 'Desconectado',
}

const DICA: Record<EstadoDaConexao, string> = {
  conectado: 'Prazos novos aparecem na lista assim que são calculados.',
  reconectando: 'A conexão caiu. O painel tenta de novo e busca a lista ao voltar.',
  desconectado: 'Sem conexão com o notificacao-service. A lista pode estar desatualizada.',
}

export function IndicadorAoVivo({
  estado,
  jaConectou,
}: {
  estado: EstadoDaConexao
  jaConectou: boolean
}) {
  const texto = estado === 'reconectando' && !jaConectou ? 'Conectando' : TEXTO[estado]
  return (
    <p className={estilos.indicador} data-estado={estado} role="status" title={DICA[estado]}>
      <span className={estilos.luz} aria-hidden="true" />
      <span>{texto}</span>
    </p>
  )
}
