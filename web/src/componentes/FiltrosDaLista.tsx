import { URGENCIA, type Urgencia } from '../dominio/urgencia'
import botoes from '../estilos/botoes.module.css'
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
        <label htmlFor="busca-processo">Buscar pelo número do processo</label>
        <input
          id="busca-processo"
          type="search"
          inputMode="numeric"
          autoComplete="off"
          placeholder="Ex.: 0001234-03.2026"
          maxLength={25}
          value={processo}
          onChange={(evento) => {
            aoMudarProcesso(evento.target.value.replace(/[^\d.-]/g, ''))
          }}
        />
      </div>
      <p className={estilos.situacao} aria-live="polite">
        {urgencia && (
          <>
            <span>
              Mostrando só <strong>{URGENCIA[urgencia].nome.toLowerCase()}</strong>
            </span>
            <button type="button" className={botoes.discreto} onClick={aoLimparUrgencia}>
              Mostrar todos
            </button>
          </>
        )}
        {atualizando && <span className={estilos.atualizando}>Atualizando</span>}
      </p>
    </div>
  )
}
