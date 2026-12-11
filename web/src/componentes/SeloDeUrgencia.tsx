import { URGENCIA, type Urgencia } from '../dominio/urgencia'
import estilos from './SeloDeUrgencia.module.css'

const CLASSE: Record<Urgencia, string | undefined> = {
  VENCIDO: estilos.vencido,
  VENCE_HOJE: estilos.venceHoje,
  CRITICO: estilos.critico,
  ATENCAO: estilos.atencao,
  NORMAL: estilos.normal,
}

/** A urgência com cor e com o nome escrito, para nunca depender só da cor. */
export function SeloDeUrgencia({ urgencia }: { urgencia: Urgencia }) {
  return (
    <span
      className={`${estilos.selo ?? ''} ${CLASSE[urgencia] ?? ''}`}
      title={URGENCIA[urgencia].criterio}
    >
      {URGENCIA[urgencia].nome}
    </span>
  )
}
