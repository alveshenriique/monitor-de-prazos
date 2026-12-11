import type { ResumoPorUrgencia as Resumo } from '../api/consultas'
import { URGENCIA, URGENCIAS, type Urgencia } from '../dominio/urgencia'
import estilos from './ResumoPorUrgencia.module.css'

interface Props {
  resumo: Resumo | undefined
  carregando: boolean
  selecionada: Urgencia | null
  aoSelecionar: (urgencia: Urgencia | null) => void
}

/**
 * Uma régua com a contagem de cada urgência. Cada contagem também filtra a lista; tocar de novo limpa o
 * filtro.
 */
export function ResumoPorUrgencia({ resumo, carregando, selecionada, aoSelecionar }: Props) {
  return (
    <section aria-labelledby="titulo-do-resumo" className={estilos.resumo}>
      <h2 id="titulo-do-resumo" className="visualmente-oculto">
        Prazos por urgência
      </h2>
      <ul className={estilos.regua}>
        {URGENCIAS.map((urgencia) => {
          const quantidade = resumo?.[urgencia]
          const ativa = selecionada === urgencia
          return (
            <li key={urgencia}>
              <button
                type="button"
                className={estilos.contagem}
                data-urgencia={urgencia}
                aria-pressed={ativa}
                onClick={() => {
                  aoSelecionar(ativa ? null : urgencia)
                }}
              >
                <span className={`${estilos.numero ?? ''} numeros`} aria-busy={carregando}>
                  {quantidade ?? '–'}
                </span>
                <span className={estilos.rotulo}>
                  {URGENCIA[urgencia].contagem(quantidade ?? 0)}
                </span>
              </button>
            </li>
          )
        })}
      </ul>
    </section>
  )
}
