import type { Prazo } from '../api/tipos'

function dia(data: string) {
  return new Date(`${data}T00:00:00Z`).getUTCDay()
}

/**
 * Prazo de 5 dias úteis disponibilizado em 18 de dezembro de 2026, que atravessa o recesso forense de 20 de
 * dezembro a 20 de janeiro, com o Natal e a Confraternização Universal no meio.
 */
export const PRAZO_NO_RECESSO: Prazo = {
  id: '10b7b040-b431-45dd-9022-e8616b0514b1',
  numeroProcesso: '0001234-03.2026.8.26.0100',
  dataDisponibilizacao: '2026-12-18',
  dataPublicacao: '2026-12-21',
  inicioContagem: '2027-01-21',
  vencimento: '2027-01-27',
  diasUteis: 5,
  registradoEm: '2026-12-18T12:00:00Z',
  diasDesconsiderados: [
    { data: '2026-12-19', motivo: 'FIM_DE_SEMANA', descricao: 'Sábado' },
    { data: '2026-12-20', motivo: 'FIM_DE_SEMANA', descricao: 'Domingo' },
    ...Array.from({ length: 30 }, (_, i) => {
      const data = new Date(Date.UTC(2026, 11, 22 + i)).toISOString().slice(0, 10)
      if (data === '2026-12-25') {
        return { data, motivo: 'FERIADO_NACIONAL', descricao: 'Natal' }
      }
      if (data === '2027-01-01') {
        return { data, motivo: 'FERIADO_NACIONAL', descricao: 'Confraternização Universal' }
      }
      if (dia(data) === 0 || dia(data) === 6) {
        return { data, motivo: 'FIM_DE_SEMANA', descricao: dia(data) === 0 ? 'Domingo' : 'Sábado' }
      }
      return { data, motivo: 'RECESSO', descricao: 'Recesso forense' }
    }),
    { data: '2027-01-23', motivo: 'FIM_DE_SEMANA', descricao: 'Sábado' },
    { data: '2027-01-24', motivo: 'FIM_DE_SEMANA', descricao: 'Domingo' },
  ],
}

const FERIADOS_NACIONAIS: Record<string, string> = {
  '12-25': 'Natal',
  '01-01': 'Confraternização Universal',
}

function proximoDia(data: string): string {
  const d = new Date(`${data}T00:00:00Z`)
  d.setUTCDate(d.getUTCDate() + 1)
  return d.toISOString().slice(0, 10)
}

/**
 * Monta os dias desconsiderados como o prazos-service faria perto do recesso, na ordem de motivos de
 * docs/REGRAS-DE-PRAZO.md: fim de semana, feriado nacional e recesso de 20/12 a 20/01.
 */
export function prazoPertoDoRecesso(datas: {
  dataDisponibilizacao: string
  dataPublicacao: string
  inicioContagem: string
  vencimento: string
  diasUteis: number
}): Prazo {
  const diasDesconsiderados = []
  for (
    let data = proximoDia(datas.dataDisponibilizacao);
    data <= datas.vencimento;
    data = proximoDia(data)
  ) {
    if (data === datas.dataPublicacao) continue
    const mesEDia = data.slice(5)
    const feriado = FERIADOS_NACIONAIS[mesEDia]
    if (dia(data) === 0 || dia(data) === 6) {
      diasDesconsiderados.push({
        data,
        motivo: 'FIM_DE_SEMANA',
        descricao: dia(data) === 0 ? 'Domingo' : 'Sábado',
      })
    } else if (feriado) {
      diasDesconsiderados.push({ data, motivo: 'FERIADO_NACIONAL', descricao: feriado })
    } else if (mesEDia >= '12-20' || mesEDia <= '01-20') {
      diasDesconsiderados.push({ data, motivo: 'RECESSO', descricao: 'Recesso forense' })
    }
  }
  return {
    id: '5f1d2c7e-3a4b-4c5d-8e9f-0a1b2c3d4e5f',
    numeroProcesso: '0001234-03.2026.8.26.0100',
    registradoEm: `${datas.dataDisponibilizacao}T12:00:00Z`,
    ...datas,
    diasDesconsiderados,
  }
}
