import { URGENCIA, type Urgencia } from '../dominio/urgencia'
import estilos from './FiltrosDaLista.module.css'

interface Props {
  processo: string
  aoMudarProcesso: (processo: string) => void
  urgencia: Urgencia | null
  aoLimparUrgencia: () => void
  atualizando: boolean
}

export function FiltrosDaLista({
  processo,
  aoMudarProcesso,
  urgencia,
  aoLimparUrgencia,
  atualizando,
}: Props) {
  return (
    <div className={estilos.filtros}>
      <div className={estilos.busca}>
        <label htmlFor="busca-processo" className="visualmente-oculto">
          Buscar pelo número do processo
        </label>
        <svg className={estilos.lupa} viewBox="0 0 16 16" aria-hidden="true">
          <circle cx="7" cy="7" r="4.75" />
          <path d="m10.5 10.5 3.25 3.25" />
        </svg>
        <input
          id="busca-processo"
          className="mono"
          type="search"
          inputMode="numeric"
          autoComplete="off"
          placeholder="Buscar pelo número do processo"
          maxLength={25}
          value={processo}
          onChange={(evento) => {
            aoMudarProcesso(evento.target.value.replace(/[^\d.-]/g, ''))
          }}
        />
      </div>
      <p className={estilos.situacao} aria-live="polite">
        {atualizando && <span className={estilos.atualizando}>Atualizando</span>}
        {urgencia && (
          <span className={estilos.filtroAtivo} data-urgencia={urgencia}>
            <span className={estilos.ponto} aria-hidden="true" />
            <span>
              <span className="visualmente-oculto">Filtrando por </span>
              {URGENCIA[urgencia].resumo}
            </span>
            <button
              type="button"
              className={estilos.limpar}
              onClick={aoLimparUrgencia}
              aria-label="Limpar filtro de urgência"
              title="Limpar filtro de urgência"
            >
              <svg viewBox="0 0 16 16" aria-hidden="true">
                <path d="m4.5 4.5 7 7m0-7-7 7" />
              </svg>
            </button>
          </span>
        )}
      </p>
    </div>
  )
}
