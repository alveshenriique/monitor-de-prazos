import type { UseQueryResult } from '@tanstack/react-query'
import { mensagemDoErro } from '../api/problemas'
import type { Pagina, PrazoMonitorado } from '../api/tipos'
import type { DataIso } from '../dominio/datas'
import botoes from '../estilos/botoes.module.css'
import { LinhaDePrazo } from './LinhaDePrazo'
import estilos from './ListaDePrazos.module.css'

interface Props {
  consulta: UseQueryResult<Pagina<PrazoMonitorado>>
  hoje: DataIso
  recentes: ReadonlySet<string>
  filtrando: boolean
  aoAbrir: (prazo: PrazoMonitorado) => void
  aoMudarPagina: (pagina: number) => void
  aoLimparFiltros: () => void
  aoSimular: () => void
}

export function ListaDePrazos({
  consulta,
  hoje,
  recentes,
  filtrando,
  aoAbrir,
  aoMudarPagina,
  aoLimparFiltros,
  aoSimular,
}: Props) {
  const { data: pagina, isPending, isError, error, refetch } = consulta

  if (isPending) {
    return (
      <div className={estilos.estado} role="status">
        <ol className={estilos.esqueleto} aria-hidden="true">
          {Array.from({ length: 5 }, (_, i) => (
            <li key={i} />
          ))}
        </ol>
        <p>Carregando os prazos monitorados</p>
      </div>
    )
  }

  if (isError) {
    return (
      <div className={`${estilos.estado ?? ''} ${estilos.erro ?? ''}`} role="alert">
        <h2>Não foi possível carregar os prazos</h2>
        <p>{mensagemDoErro(error)}</p>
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
    )
  }

  if (pagina.itens.length === 0) {
    return filtrando ? (
      <div className={estilos.estado}>
        <h2>Nenhum prazo com estes filtros</h2>
        <p>Confira o número buscado ou veja todas as urgências.</p>
        <button type="button" className={botoes.secundario} onClick={aoLimparFiltros}>
          Limpar filtros
        </button>
      </div>
    ) : (
      <div className={estilos.estado}>
        <h2>Nenhum prazo monitorado ainda</h2>
        <p>Registre uma publicação e acompanhe o prazo chegar aqui em poucos segundos.</p>
        <button type="button" className={botoes.primario} onClick={aoSimular}>
          Simular publicação
        </button>
      </div>
    )
  }

  return (
    <section aria-labelledby="titulo-da-lista">
      <h2 id="titulo-da-lista" className="visualmente-oculto">
        Prazos em ordem de vencimento
      </h2>
      <div className={estilos.tabela}>
        <div className={estilos.cabecalho} aria-hidden="true">
          <span>Vencimento</span>
          <span>Urgência</span>
          <span>Processo</span>
          <span>Publicação</span>
          <span>Prazo</span>
        </div>
        <ol className={estilos.lista} aria-labelledby="titulo-da-lista">
          {pagina.itens.map((prazo) => (
            <LinhaDePrazo
              key={prazo.prazoId}
              prazo={prazo}
              hoje={hoje}
              novo={recentes.has(prazo.prazoId)}
              aoAbrir={aoAbrir}
            />
          ))}
        </ol>
      </div>
      {pagina.totalPaginas > 1 && (
        <nav className={estilos.paginacao} aria-label="Páginas da lista">
          <button
            type="button"
            className={botoes.secundario}
            disabled={pagina.pagina === 0}
            onClick={() => {
              aoMudarPagina(pagina.pagina - 1)
            }}
          >
            Anterior
          </button>
          <span className="numeros">
            Página {pagina.pagina + 1} de {pagina.totalPaginas}, {pagina.totalItens} prazos
          </span>
          <button
            type="button"
            className={botoes.secundario}
            disabled={pagina.pagina >= pagina.totalPaginas - 1}
            onClick={() => {
              aoMudarPagina(pagina.pagina + 1)
            }}
          >
            Próxima
          </button>
        </nav>
      )}
    </section>
  )
}
