import { URGENCIA, type Urgencia } from '../dominio/urgencia'
import estilos from './SeloDeUrgencia.module.css'

/** A urgência com um ponto colorido e o nome escrito, para nunca depender só da cor. */
export function SeloDeUrgencia({ urgencia }: { urgencia: Urgencia }) {
  return (
    <span className={estilos.selo} data-urgencia={urgencia} title={URGENCIA[urgencia].criterio}>
      <span className={estilos.ponto} aria-hidden="true" />
      {URGENCIA[urgencia].nome}
    </span>
  )
}
