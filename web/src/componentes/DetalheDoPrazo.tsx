import { useMemo } from 'react'
import { usePrazo } from '../api/consultas'
import { mensagemDoErro } from '../api/problemas'
import type { PrazoMonitorado } from '../api/tipos'
import { montarDiasDoPrazo, resumirPrazo } from '../dominio/calendario'
import { diaDaSemana, formatarData, type DataIso } from '../dominio/datas'
import { urgenciaExibida } from '../dominio/urgencia'
import botoes from '../estilos/botoes.module.css'
import { CalendarioDoPrazo } from './CalendarioDoPrazo'
import estilos from './DetalheDoPrazo.module.css'
import { LinhaDoTempo } from './LinhaDoTempo'
import { SeloDeUrgencia } from './SeloDeUrgencia'

interface Props {
  /** O item da lista, que já tem número, urgência e vencimento enquanto o detalhe carrega. */
  monitorado: PrazoMonitorado
  hoje: DataIso
}

/**
 * O detalhe vem do prazos-service, dono do cálculo, porque só ele guarda a data de disponibilização.
 */
export function DetalheDoPrazo({ monitorado, hoje }: Props) {
  const { data: prazo, isPending, isError, error, refetch } = usePrazo(monitorado.prazoId)
  const exibida = urgenciaExibida(monitorado.vencimento, hoje)
  const resumo = useMemo(() => (prazo ? resumirPrazo(montarDiasDoPrazo(prazo)) : ''), [prazo])

  return (
    <article className={estilos.detalhe} data-urgencia={exibida.urgencia}>
      <header className={estilos.topo}>
        <p className={`${estilos.processo ?? ''} mono`}>{monitorado.numeroProcesso}</p>
        <dl className={estilos.destaques}>
          <div className={estilos.vencimento}>
            <dt>Vencimento</dt>
            <dd>
              <span className={`${estilos.dataDoVencimento ?? ''} mono`}>
                {formatarData(monitorado.vencimento)}
              </span>{' '}
              <span className={estilos.semana}>{diaDaSemana(monitorado.vencimento)}</span>
            </dd>
            <dd className={estilos.relativo}>{exibida.descricao}</dd>
          </div>
          <div>
            <dt>Urgência</dt>
            <dd>
              <SeloDeUrgencia urgencia={exibida.urgencia} />
            </dd>
          </div>
          <div>
            <dt>Prazo</dt>
            <dd className={estilos.valor}>{monitorado.diasUteis} dias úteis</dd>
          </div>
        </dl>
      </header>

      {isPending && (
        <p role="status" className={estilos.aviso}>
          Carregando o cálculo do prazo
        </p>
      )}

      {isError && (
        <div role="alert" className={estilos.erro}>
          <p>Não foi possível carregar o cálculo do prazo. {mensagemDoErro(error)}</p>
          <button
            type="button"
            className={botoes.secundario}
            onClick={() => {
              void refetch()
            }}
          >
            Tentar de novo
          </button>
        </div>
      )}

      {prazo && (
        <>
          <section aria-labelledby="titulo-linha-do-tempo" className={estilos.secao}>
            <h3 id="titulo-linha-do-tempo" className={estilos.tituloDaSecao}>
              Da disponibilização ao vencimento
            </h3>
            <LinhaDoTempo prazo={prazo} />
          </section>
          <section aria-labelledby="titulo-calendario" className={estilos.secao}>
            <h3 id="titulo-calendario" className={estilos.tituloDaSecao}>
              Dia a dia
            </h3>
            <p className={estilos.resumo}>{resumo}</p>
            <CalendarioDoPrazo prazo={prazo} />
          </section>
        </>
      )}
    </article>
  )
}
