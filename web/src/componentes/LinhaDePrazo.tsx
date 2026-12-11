import type { PrazoMonitorado } from '../api/tipos'
import { diaDaSemana, formatarData, formatarDiaEMes, type DataIso } from '../dominio/datas'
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
    <li className={estilos.item} data-novo={novo || undefined}>
      <button
        type="button"
        className={estilos.linha}
        onClick={() => {
          aoAbrir(prazo)
        }}
      >
        <span className={estilos.vencimento}>
          <span className={`${estilos.dia ?? ''} numeros`}>
            {formatarDiaEMes(prazo.vencimento)}
          </span>
          <span className={estilos.semana}>
            {diaDaSemana(prazo.vencimento)} {prazo.vencimento.slice(0, 4)}
          </span>
        </span>
        <span className={estilos.urgencia}>
          <SeloDeUrgencia urgencia={exibida.urgencia} />
          <span className={estilos.descricao}>{exibida.descricao}</span>
        </span>
        <span className={estilos.processo}>
          <span className="visualmente-oculto">Processo </span>
          <span className="numeros">{prazo.numeroProcesso}</span>
        </span>
        <span className={estilos.detalhe}>
          Publicado em <span className="numeros">{formatarData(prazo.dataPublicacao)}</span>
        </span>
        <span className={estilos.detalhe}>
          <span className="numeros">{prazo.diasUteis}</span> dias úteis
        </span>
        {novo && <span className={estilos.etiquetaNovo}>Novo</span>}
      </button>
    </li>
  )
}
