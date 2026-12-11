import { useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useRef, useState } from 'react'
import {
  chaves,
  receberPrazoAoVivo,
  usePrazosMonitorados,
  useResumoPorUrgencia,
} from './api/consultas'
import { enderecoDoStream } from './api/cliente'
import type { FiltroDaLista, PrazoMonitorado } from './api/tipos'
import { useConexaoAoVivo } from './ao-vivo/useConexaoAoVivo'
import { useHoje } from './ao-vivo/useHoje'
import { useValorAtrasado } from './ao-vivo/useValorAtrasado'
import estilos from './App.module.css'
import { Cabecalho } from './componentes/Cabecalho'
import { DetalheDoPrazo } from './componentes/DetalheDoPrazo'
import { FiltrosDaLista } from './componentes/FiltrosDaLista'
import { FormularioDeSimulacao } from './componentes/FormularioDeSimulacao'
import { ListaDePrazos } from './componentes/ListaDePrazos'
import { PainelLateral } from './componentes/PainelLateral'
import { ResumoPorUrgencia } from './componentes/ResumoPorUrgencia'
import type { Urgencia } from './dominio/urgencia'

/** Tempo em que um prazo recebido ao vivo fica destacado na lista. */
const DESTAQUE_DO_NOVO_MS = 6_000

type Painel = { tipo: 'detalhe'; prazo: PrazoMonitorado } | { tipo: 'simulacao' } | null

export function App() {
  const cliente = useQueryClient()
  const hoje = useHoje()
  const [urgencia, setUrgencia] = useState<Urgencia | null>(null)
  const [processo, setProcesso] = useState('')
  const [pagina, setPagina] = useState(0)
  const [painel, setPainel] = useState<Painel>(null)
  const [recentes, setRecentes] = useState<ReadonlySet<string>>(new Set())
  const temporizadores = useRef(new Set<ReturnType<typeof setTimeout>>())

  const processoBuscado = useValorAtrasado(processo, 300)
  const filtro: FiltroDaLista = { urgencia, processo: processoBuscado, pagina }
  const lista = usePrazosMonitorados(filtro)
  const resumo = useResumoPorUrgencia()

  const destacar = useCallback((prazoId: string) => {
    setRecentes((atuais) => new Set(atuais).add(prazoId))
    const temporizador = setTimeout(() => {
      temporizadores.current.delete(temporizador)
      setRecentes((atuais) => {
        const proximos = new Set(atuais)
        proximos.delete(prazoId)
        return proximos
      })
    }, DESTAQUE_DO_NOVO_MS)
    temporizadores.current.add(temporizador)
  }, [])

  useEffect(() => {
    const pendentes = temporizadores.current
    return () => {
      pendentes.forEach(clearTimeout)
    }
  }, [])

  const conexao = useConexaoAoVivo({
    endereco: enderecoDoStream(),
    aoReceber: (prazo) => {
      receberPrazoAoVivo(cliente, prazo)
      destacar(prazo.prazoId)
    },
    aoConectar: () => {
      void cliente.invalidateQueries({ queryKey: chaves.monitorados })
    },
  })

  const mudarUrgencia = (nova: Urgencia | null) => {
    setUrgencia(nova)
    setPagina(0)
  }
  const mudarProcesso = (novo: string) => {
    setProcesso(novo)
    setPagina(0)
  }
  const abrirSimulacao = () => {
    setPainel({ tipo: 'simulacao' })
  }

  return (
    <div className={estilos.pagina}>
      <Cabecalho
        estado={conexao.estado}
        jaConectou={conexao.jaConectou}
        aoSimular={abrirSimulacao}
      />
      <main>
        <ResumoPorUrgencia
          resumo={resumo.data}
          carregando={resumo.isFetching}
          selecionada={urgencia}
          aoSelecionar={mudarUrgencia}
        />
        <FiltrosDaLista
          processo={processo}
          aoMudarProcesso={mudarProcesso}
          urgencia={urgencia}
          aoLimparUrgencia={() => {
            mudarUrgencia(null)
          }}
          atualizando={lista.isFetching && !lista.isPending}
        />
        <ListaDePrazos
          consulta={lista}
          hoje={hoje}
          recentes={recentes}
          filtrando={urgencia !== null || processoBuscado.trim() !== ''}
          aoAbrir={(prazo) => {
            setPainel({ tipo: 'detalhe', prazo })
          }}
          aoMudarPagina={setPagina}
          aoLimparFiltros={() => {
            mudarUrgencia(null)
            mudarProcesso('')
          }}
          aoSimular={abrirSimulacao}
        />
      </main>

      {painel?.tipo === 'detalhe' && (
        <PainelLateral
          titulo="Detalhe do prazo"
          aoFechar={() => {
            setPainel(null)
          }}
        >
          <DetalheDoPrazo monitorado={painel.prazo} hoje={hoje} />
        </PainelLateral>
      )}
      {painel?.tipo === 'simulacao' && (
        <PainelLateral
          titulo="Simular publicação"
          largura="estreita"
          aoFechar={() => {
            setPainel(null)
          }}
        >
          <FormularioDeSimulacao hoje={hoje} />
        </PainelLateral>
      )}
    </div>
  )
}
