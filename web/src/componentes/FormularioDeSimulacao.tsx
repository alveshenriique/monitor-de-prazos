import { useId, useState, type SubmitEvent } from 'react'
import { useRegistrarPublicacao } from '../api/consultas'
import { errosDoProblema, SEM_ERROS, type Campo, type ErrosDoFormulario } from '../api/problemas'
import type { NovaPublicacao, Prazo } from '../api/tipos'
import { gerarNumero } from '../dominio/cnj'
import { formatarData, type DataIso } from '../dominio/datas'
import botoes from '../estilos/botoes.module.css'
import estilos from './FormularioDeSimulacao.module.css'

interface Valores {
  numeroProcesso: string
  dataDisponibilizacao: DataIso
  prazoEmDias: string
}

function novaChave(): string {
  return crypto.randomUUID()
}

export function FormularioDeSimulacao({ hoje }: { hoje: DataIso }) {
  const id = useId()
  const registrar = useRegistrarPublicacao()
  const [valores, setValores] = useState<Valores>({
    numeroProcesso: '',
    dataDisponibilizacao: hoje,
    prazoEmDias: '15',
  })
  // A mesma chave vale para reenvios do mesmo conteúdo, como depois de uma falha de rede.
  const [chave, setChave] = useState(novaChave)
  const [erros, setErros] = useState<ErrosDoFormulario>(SEM_ERROS)
  const [registrado, setRegistrado] = useState<Prazo | null>(null)

  const mudar = (campo: keyof Valores, valor: string) => {
    setValores((atuais) => ({ ...atuais, [campo]: valor }))
    setChave(novaChave())
    setRegistrado(null)
    setErros((atuais) => ({
      ...atuais,
      campos: Object.fromEntries(Object.entries(atuais.campos).filter(([nome]) => nome !== campo)),
    }))
  }

  const enviar = (evento: SubmitEvent<HTMLFormElement>) => {
    evento.preventDefault()
    setErros(SEM_ERROS)
    setRegistrado(null)
    const publicacao: NovaPublicacao = {
      numeroProcesso: valores.numeroProcesso.trim(),
      dataDisponibilizacao: valores.dataDisponibilizacao,
      prazoEmDias: Number(valores.prazoEmDias),
    }
    registrar.mutate(
      { publicacao, chave },
      {
        onSuccess: (prazo) => {
          setRegistrado(prazo)
          setChave(novaChave())
        },
        onError: (erro) => {
          setErros(errosDoProblema(erro))
        },
      },
    )
  }

  const idDoErro = (campo: Campo) => `${id}-${campo}-erro`
  const atributosDoCampo = (campo: Campo) =>
    erros.campos[campo]
      ? { 'aria-invalid': true, 'aria-describedby': idDoErro(campo) }
      : { 'aria-invalid': false }

  return (
    <form className={estilos.formulario} onSubmit={enviar} noValidate>
      <p className={estilos.introducao}>
        Registra uma intimação no prazos-service, como se ela tivesse saído no DJe. O prazo
        calculado aparece na lista ao vivo em poucos segundos.
      </p>

      {erros.geral && (
        <div className={estilos.erroGeral} role="alert">
          <p className={estilos.tituloDoAviso}>{erros.geral.titulo}</p>
          <p>{erros.geral.detalhe}</p>
        </div>
      )}

      {registrado && (
        <div className={estilos.sucesso} role="status">
          <p className={estilos.tituloDoAviso}>Publicação registrada</p>
          <p>
            O prazo do processo <span className="mono">{registrado.numeroProcesso}</span> vence em{' '}
            <span className="mono">{formatarData(registrado.vencimento)}</span>.
          </p>
        </div>
      )}

      <div className={estilos.campo}>
        <label htmlFor={`${id}-numero`}>Número do processo</label>
        <div className={estilos.comBotao}>
          <input
            id={`${id}-numero`}
            className="mono"
            name="numeroProcesso"
            inputMode="numeric"
            autoComplete="off"
            placeholder="NNNNNNN-DD.AAAA.J.TR.OOOO"
            value={valores.numeroProcesso}
            onChange={(evento) => {
              mudar('numeroProcesso', evento.target.value)
            }}
            {...atributosDoCampo('numeroProcesso')}
          />
          <button
            type="button"
            className={botoes.secundario}
            onClick={() => {
              mudar('numeroProcesso', gerarNumero(Number(hoje.slice(0, 4))))
            }}
          >
            Gerar número válido
          </button>
          {erros.campos.numeroProcesso && (
            <p id={idDoErro('numeroProcesso')} className={estilos.erroDoCampo}>
              {erros.campos.numeroProcesso}
            </p>
          )}
        </div>
      </div>

      <div className={estilos.linha}>
        <div className={estilos.campo}>
          <label htmlFor={`${id}-data`}>Disponibilização no DJe</label>
          <input
            id={`${id}-data`}
            name="dataDisponibilizacao"
            type="date"
            value={valores.dataDisponibilizacao}
            onChange={(evento) => {
              mudar('dataDisponibilizacao', evento.target.value)
            }}
            {...atributosDoCampo('dataDisponibilizacao')}
          />
          {erros.campos.dataDisponibilizacao && (
            <p id={idDoErro('dataDisponibilizacao')} className={estilos.erroDoCampo}>
              {erros.campos.dataDisponibilizacao}
            </p>
          )}
        </div>

        <div className={estilos.campo}>
          <label htmlFor={`${id}-prazo`}>Prazo em dias úteis</label>
          <input
            id={`${id}-prazo`}
            name="prazoEmDias"
            type="number"
            inputMode="numeric"
            min={1}
            value={valores.prazoEmDias}
            onChange={(evento) => {
              mudar('prazoEmDias', evento.target.value)
            }}
            {...atributosDoCampo('prazoEmDias')}
          />
          {erros.campos.prazoEmDias && (
            <p id={idDoErro('prazoEmDias')} className={estilos.erroDoCampo}>
              {erros.campos.prazoEmDias}
            </p>
          )}
        </div>
      </div>

      <button type="submit" className={botoes.primario} disabled={registrar.isPending}>
        {registrar.isPending ? 'Registrando' : 'Registrar publicação'}
      </button>
    </form>
  )
}
