import { describe, expect, it } from 'vitest'
import { calcularUrgencia, descreverVencimento, urgenciaExibida } from './urgencia'

const HOJE = '2026-12-10'

describe('urgência exibida', () => {
  it.each([
    ['2026-01-01', 'VENCIDO'],
    ['2026-12-09', 'VENCIDO'],
    ['2026-12-10', 'VENCE_HOJE'],
    ['2026-12-11', 'CRITICO'],
    ['2026-12-12', 'CRITICO'],
    ['2026-12-13', 'ATENCAO'],
    ['2026-12-15', 'ATENCAO'],
    ['2026-12-16', 'NORMAL'],
    ['2027-06-30', 'NORMAL'],
  ])(
    'vencimento em %s é %s, contando dias corridos como o notificacao-service',
    (vencimento, esperada) => {
      expect(calcularUrgencia(vencimento, HOJE)).toBe(esperada)
    },
  )

  it('conta os dias corridos através da virada do ano', () => {
    expect(calcularUrgencia('2027-01-02', '2026-12-31')).toBe('CRITICO')
    expect(calcularUrgencia('2027-01-05', '2026-12-31')).toBe('ATENCAO')
    expect(calcularUrgencia('2027-01-06', '2026-12-31')).toBe('NORMAL')
  })

  it('muda de urgência quando o dia muda, com o painel aberto', () => {
    expect(urgenciaExibida('2026-12-12', '2026-12-10').urgencia).toBe('CRITICO')
    expect(urgenciaExibida('2026-12-12', '2026-12-12').urgencia).toBe('VENCE_HOJE')
    expect(urgenciaExibida('2026-12-12', '2026-12-13').urgencia).toBe('VENCIDO')
  })

  it.each([
    [-3, 'venceu há 3 dias'],
    [-1, 'venceu ontem'],
    [0, 'vence hoje'],
    [1, 'vence amanhã'],
    [5, 'vence em 5 dias'],
  ])('descreve %i dias como %s', (dias, texto) => {
    expect(descreverVencimento(dias)).toBe(texto)
  })
})
