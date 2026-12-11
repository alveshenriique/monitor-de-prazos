import { usePrazo } from '../api/consultas'
import { mensagemDoErro } from '../api/problemas'
import type { PrazoMonitorado } from '../api/tipos'
import type { DataIso } from '../dominio/datas'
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

  return (
    <article className={estilos.detalhe}>
      <header className={estilos.cabecalho}>
        <p className={`${estilos.processo ?? ''} numeros`}>{monitorado.numeroProcesso}</p>
        <p className={estilos.situacao}>
          <SeloDeUrgencia urgencia={exibida.urgencia} />
          <span>
            {exibida.descricao}. Prazo de {monitorado.diasUteis} dias úteis.
          </span>
        </p>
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
            <h3 id="titulo-linha-do-tempo">Da disponibilização ao vencimento</h3>
            <LinhaDoTempo prazo={prazo} />
          </section>
          <section aria-labelledby="titulo-calendario" className={estilos.secao}>
            <h3 id="titulo-calendario">Dia a dia</h3>
            <p className={estilos.introducao}>
              Os números azuis são os dias contados. Os dias riscados não contam, e o motivo aparece
              no dia e na legenda.
            </p>
            <CalendarioDoPrazo prazo={prazo} />
          </section>
        </>
      )}
    </article>
  )
}
