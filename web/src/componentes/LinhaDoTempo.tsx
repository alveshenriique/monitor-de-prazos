import type { Prazo } from '../api/tipos'
import { diaDaSemana, diasEntre, formatarData, type DataIso } from '../dominio/datas'
import estilos from './LinhaDoTempo.module.css'

interface Marco {
  nome: string
  data: DataIso
  explicacao: string
  tipo: 'disponibilizacao' | 'publicacao' | 'inicio' | 'vencimento'
}

function intervalo(dias: number): string {
  return dias === 1 ? '1 dia' : `${dias} dias`
}

/** Os quatro marcos do prazo, da esquerda para a direita, com os dias corridos entre eles. */
export function LinhaDoTempo({ prazo }: { prazo: Prazo }) {
  const marcos: Marco[] = [
    {
      nome: 'Disponibilização',
      data: prazo.dataDisponibilizacao,
      explicacao: 'A intimação aparece no Diário da Justiça eletrônico.',
      tipo: 'disponibilizacao',
    },
    {
      nome: 'Publicação',
      data: prazo.dataPublicacao,
      explicacao: 'Primeiro dia com expediente depois da disponibilização.',
      tipo: 'publicacao',
    },
    {
      nome: 'Início',
      data: prazo.inicioContagem,
      explicacao: 'Primeiro dia útil depois da publicação. É o dia 1 do prazo.',
      tipo: 'inicio',
    },
    {
      nome: 'Vencimento',
      data: prazo.vencimento,
      explicacao: `Dia ${prazo.diasUteis}, o último do prazo de ${prazo.diasUteis} dias úteis.`,
      tipo: 'vencimento',
    },
  ]
  return (
    <ol className={estilos.linha} aria-label="Linha do tempo do prazo">
      {marcos.map((marco, i) => {
        const proximo = marcos[i + 1]
        return (
          <li
            key={marco.tipo}
            className={estilos.marco}
            data-tipo={marco.tipo}
            title={marco.explicacao}
          >
            <span className={estilos.trilho} aria-hidden={!proximo || undefined}>
              <span className={estilos.ponto} aria-hidden="true" />
              {proximo && (
                <span className={estilos.intervalo}>
                  <span className="visualmente-oculto">, </span>
                  {intervalo(diasEntre(marco.data, proximo.data))}
                  <span className="visualmente-oculto">
                    {' '}
                    corridos até {proximo.nome.toLowerCase()}
                  </span>
                </span>
              )}
            </span>
            <span className={estilos.nome}>{marco.nome}</span>
            <span className={estilos.data}>
              <span className="mono">{formatarData(marco.data)}</span>{' '}
              <span className={estilos.semana}>{diaDaSemana(marco.data)}</span>
            </span>
          </li>
        )
      })}
    </ol>
  )
}
