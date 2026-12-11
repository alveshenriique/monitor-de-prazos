import type { PrazoMonitorado } from '../api/tipos'
import { diaDaSemana, formatarData, type DataIso } from '../dominio/datas'
import { urgenciaExibida } from '../dominio/urgencia'
import estilos from './LinhaDePrazo.module.css'
import { SeloDeUrgencia } from './SeloDeUrgencia'

interface Props {
  prazo: PrazoMonitorado
  hoje: DataIso
  novo: boolean
  aoAbrir: (prazo: PrazoMonitorado) => void
}

export function LinhaDePrazo({ prazo, hoje, novo, aoAbrir }: Props) {
  const exibida = urgenciaExibida(prazo.vencimento, hoje)
  return (
    <li className={estilos.item} data-urgencia={exibida.urgencia} data-novo={novo || undefined}>
      <button
        type="button"
        className={estilos.linha}
        aria-haspopup="dialog"
        onClick={() => {
          aoAbrir(prazo)
        }}
      >
        <span className={estilos.vencimento}>
          <span className={estilos.data}>
            <span className="mono">{formatarData(prazo.vencimento)}</span>{' '}
            <span className={estilos.semana}>{diaDaSemana(prazo.vencimento)}</span>
          </span>
          <span className={estilos.relativo}>{exibida.descricao}</span>
        </span>
        <span className={estilos.urgencia}>
          <SeloDeUrgencia urgencia={exibida.urgencia} />
        </span>
        <span className={estilos.processo}>
          <span className="visualmente-oculto">Processo </span>
          <span className="mono">{prazo.numeroProcesso}</span>
          {novo && <span className={estilos.etiquetaNovo}>Novo</span>}
        </span>
        <span className={estilos.publicacao}>
          <span className="visualmente-oculto">Publicado em </span>
          <span className="mono">{formatarData(prazo.dataPublicacao)}</span>
        </span>
        <span className={estilos.prazo}>
          <span className="numeros">{prazo.diasUteis}</span> dias úteis
        </span>
        <svg className={estilos.seta} viewBox="0 0 16 16" aria-hidden="true">
          <path d="m6 3.5 4.5 4.5L6 12.5" />
        </svg>
      </button>
    </li>
  )
}
