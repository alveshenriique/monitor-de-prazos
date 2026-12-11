import type { EstadoDaConexao } from '../ao-vivo/useConexaoAoVivo'
import botoes from '../estilos/botoes.module.css'
import estilos from './Cabecalho.module.css'
import { IndicadorAoVivo } from './IndicadorAoVivo'

interface Props {
  estado: EstadoDaConexao
  jaConectou: boolean
  aoSimular: () => void
}

export function Cabecalho({ estado, jaConectou, aoSimular }: Props) {
  return (
    <header className={estilos.cabecalho}>
      <div className={estilos.identidade}>
        <h1 className={estilos.titulo}>Monitor de Prazos</h1>
        <p className={estilos.descricao}>
          Prazos processuais calculados em dias úteis e atualizados em tempo real.
        </p>
      </div>
      <div className={estilos.acoes}>
        <IndicadorAoVivo estado={estado} jaConectou={jaConectou} />
        <button type="button" className={botoes.primario} onClick={aoSimular}>
          Simular publicação
        </button>
      </div>
    </header>
  )
}
