import { ErroDeApi } from './cliente'
import type { NovaPublicacao } from './tipos'

export type Campo = keyof NovaPublicacao

export interface ErrosDoFormulario {
  geral: { titulo: string; detalhe: string } | null
  campos: Partial<Record<Campo, string>>
}

export const SEM_ERROS: ErrosDoFormulario = { geral: null, campos: {} }

const CAMPOS: readonly string[] = ['numeroProcesso', 'dataDisponibilizacao', 'prazoEmDias']

function ehCampo(nome: string): nome is Campo {
  return CAMPOS.includes(nome)
}

/** Converte o Problem Details do prazos-service em mensagens junto de cada campo. */
export function errosDoProblema(erro: unknown): ErrosDoFormulario {
  if (!(erro instanceof ErroDeApi)) {
    return { geral: { titulo: 'Algo deu errado', detalhe: 'Tente de novo.' }, campos: {} }
  }
  const campos: ErrosDoFormulario['campos'] = {}
  for (const { campo, mensagem } of erro.problema?.erros ?? []) {
    if (ehCampo(campo)) campos[campo] = mensagem
  }
  if (erro.codigo === 'numero-processo-invalido') {
    campos.numeroProcesso = erro.message
  }
  const algumCampo = Object.keys(campos).length > 0
  // O título do Problem Details é técnico, como Regra de negócio violada; o detalhe e os campos explicam.
  const titulo =
    erro.status === 0
      ? 'Sem conexão com o prazos-service'
      : 'Não foi possível registrar a publicação'
  return {
    geral: {
      titulo,
      detalhe: algumCampo ? 'Corrija os campos marcados e envie de novo.' : erro.message,
    },
    campos,
  }
}

/** Mensagem curta para uma falha ao buscar dados. */
export function mensagemDoErro(erro: unknown): string {
  return erro instanceof ErroDeApi ? erro.message : 'Algo deu errado ao buscar os dados.'
}
