import type { ResumoPorUrgencia as Resumo } from '../api/consultas'
import { URGENCIA, URGENCIAS, type Urgencia } from '../dominio/urgencia'
import estilos from './ResumoPorUrgencia.module.css'

interface Props {
  resumo: Resumo | undefined
  carregando: boolean
  selecionada: Urgencia | null
  aoSelecionar: (urgencia: Urgencia | null) => void
}

/** Vencido, vence hoje e crítico pedem ação e ganham destaque; atenção e normal ficam discretos. */
const DESTACADAS: ReadonlySet<Urgencia> = new Set(['VENCIDO', 'VENCE_HOJE', 'CRITICO'])

/**
 * Faixa compacta com a contagem de cada urgência. Cada indicador também filtra a lista; tocar de novo limpa
 * o filtro.
 */
export function ResumoPorUrgencia({ resumo, carregando, selecionada, aoSelecionar }: Props) {
  return (
    <section aria-labelledby="titulo-do-resumo" className={estilos.resumo}>
      <h2 id="titulo-do-resumo" className="visualmente-oculto">
        Prazos por urgência
      </h2>
      <ul className={estilos.faixa}>
        {URGENCIAS.map((urgencia) => {
          const quantidade = resumo?.[urgencia]
          const ativa = selecionada === urgencia
          return (
            <li key={urgencia}>
              <button
                type="button"
                className={estilos.indicador}
                data-urgencia={urgencia}
                data-destacada={DESTACADAS.has(urgencia) || undefined}
                data-com-prazos={(quantidade ?? 0) > 0 || undefined}
                aria-pressed={ativa}
                onClick={() => {
                  aoSelecionar(ativa ? null : urgencia)
                }}
                title={`${URGENCIA[urgencia].criterio} ${ativa ? 'Toque para mostrar todos.' : 'Toque para filtrar a lista.'}`}
              >
                <span className={estilos.rotulo}>
                  <span className={estilos.ponto} aria-hidden="true" />
                  {URGENCIA[urgencia].resumo}
                </span>
                <span className={`${estilos.numero ?? ''} numeros`} aria-busy={carregando}>
                  {quantidade ?? '–'}
                </span>
              </button>
            </li>
          )
        })}
      </ul>
    </section>
  )
}
