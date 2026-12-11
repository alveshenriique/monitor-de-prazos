import { diasEntre, type DataIso } from './datas'

export const URGENCIAS = ['VENCIDO', 'VENCE_HOJE', 'CRITICO', 'ATENCAO', 'NORMAL'] as const

export type Urgencia = (typeof URGENCIAS)[number]

interface DescricaoDaUrgencia {
  /** Nome curto, usado no selo de cada prazo. */
  nome: string
  /** Rótulo da contagem no resumo, no singular e no plural. */
  contagem: (quantidade: number) => string
  /** Critério, em dias corridos, para explicar o selo. */
  criterio: string
}

export const URGENCIA: Record<Urgencia, DescricaoDaUrgencia> = {
  VENCIDO: {
    nome: 'Vencido',
    contagem: (n) => (n === 1 ? 'vencido' : 'vencidos'),
    criterio: 'O vencimento já passou.',
  },
  VENCE_HOJE: {
    nome: 'Vence hoje',
    contagem: (n) => (n === 1 ? 'vence hoje' : 'vencem hoje'),
    criterio: 'O último dia do prazo é hoje.',
  },
  CRITICO: {
    nome: 'Crítico',
    contagem: (n) => (n === 1 ? 'crítico' : 'críticos'),
    criterio: 'Vence em 1 ou 2 dias corridos.',
  },
  ATENCAO: {
    nome: 'Atenção',
    contagem: () => 'em atenção',
    criterio: 'Vence em 3 a 5 dias corridos.',
  },
  NORMAL: {
    nome: 'Normal',
    contagem: (n) => (n === 1 ? 'normal' : 'normais'),
    criterio: 'Vence em mais de 5 dias corridos.',
  },
}

/**
 * A mesma regra do notificacao-service: dias corridos entre hoje e o vencimento. Calcular aqui mantém o
 * selo certo quando o painel fica aberto de um dia para o outro.
 */
export function calcularUrgencia(vencimento: DataIso, hoje: DataIso): Urgencia {
  const dias = diasEntre(hoje, vencimento)
  if (dias < 0) return 'VENCIDO'
  if (dias === 0) return 'VENCE_HOJE'
  if (dias <= 2) return 'CRITICO'
  if (dias <= 5) return 'ATENCAO'
  return 'NORMAL'
}

/** Frase curta sobre o vencimento, a partir dos dias corridos até ele. */
export function descreverVencimento(dias: number): string {
  if (dias < -1) return `Venceu há ${Math.abs(dias)} dias`
  if (dias === -1) return 'Venceu ontem'
  if (dias === 0) return 'Vence hoje'
  if (dias === 1) return 'Vence amanhã'
  return `Vence em ${dias} dias`
}

export interface UrgenciaExibida {
  urgencia: Urgencia
  diasCorridos: number
  descricao: string
}

export function urgenciaExibida(vencimento: DataIso, hoje: DataIso): UrgenciaExibida {
  const diasCorridos = diasEntre(hoje, vencimento)
  return {
    urgencia: calcularUrgencia(vencimento, hoje),
    diasCorridos,
    descricao: descreverVencimento(diasCorridos),
  }
}

export function ehUrgencia(valor: string): valor is Urgencia {
  return (URGENCIAS as readonly string[]).includes(valor)
}
