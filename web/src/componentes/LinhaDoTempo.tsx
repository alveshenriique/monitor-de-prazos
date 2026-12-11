import type { Prazo } from '../api/tipos'
import { dataPorExtenso, diaDaSemana, diasEntre, type DataIso } from '../dominio/datas'
import estilos from './LinhaDoTempo.module.css'

interface Marco {
  nome: string
  data: DataIso
  explicacao: string
}

function intervalo(dias: number): string {
  return dias === 1 ? '1 dia corrido depois' : `${dias} dias corridos depois`
}

/** Os quatro marcos do prazo, em ordem, com a distância em dias corridos entre eles. */
export function LinhaDoTempo({ prazo }: { prazo: Prazo }) {
  const marcos: Marco[] = [
    {
      nome: 'Disponibilização',
      data: prazo.dataDisponibilizacao,
      explicacao: 'A intimação aparece no Diário da Justiça eletrônico.',
    },
    {
      nome: 'Publicação',
      data: prazo.dataPublicacao,
      explicacao: 'Primeiro dia com expediente depois da disponibilização.',
    },
    {
      nome: 'Início da contagem',
      data: prazo.inicioContagem,
      explicacao: 'Primeiro dia útil depois da publicação. É o dia 1 do prazo.',
    },
    {
      nome: 'Vencimento',
      data: prazo.vencimento,
      explicacao: `Dia ${prazo.diasUteis}, o último do prazo de ${prazo.diasUteis} dias úteis.`,
    },
  ]
  return (
    <ol className={estilos.linha} aria-label="Linha do tempo do prazo">
      {marcos.map((marco, i) => {
        const anterior = marcos[i - 1]
        return (
          <li
            key={marco.nome}
            className={estilos.marco}
            data-ultimo={i === marcos.length - 1 || undefined}
          >
            {anterior && (
              <span className={estilos.intervalo}>
                {intervalo(diasEntre(anterior.data, marco.data))}
              </span>
            )}
            <span className={estilos.ponto} aria-hidden="true">
              {i + 1}
            </span>
            <span className={estilos.nome}>{marco.nome}</span>
            <span className={estilos.data}>
              <span className="numeros">{dataPorExtenso(marco.data)}</span>,{' '}
              {diaDaSemana(marco.data)}
            </span>
            <span className={estilos.explicacao}>{marco.explicacao}</span>
          </li>
        )
      })}
    </ol>
  )
}
