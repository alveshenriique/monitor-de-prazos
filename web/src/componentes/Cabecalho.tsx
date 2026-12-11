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
      <div className={estilos.marca}>
        <h1 className={estilos.titulo}>Monitor de Prazos</h1>
        <IndicadorAoVivo estado={estado} jaConectou={jaConectou} />
      </div>
      <button type="button" className={botoes.primario} onClick={aoSimular}>
        Simular publicação
      </button>
    </header>
  )
}
