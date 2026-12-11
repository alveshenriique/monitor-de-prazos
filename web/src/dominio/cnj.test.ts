import { describe, expect, it } from 'vitest'
import { calcularDigitoVerificador, gerarNumero, numeroValido } from './cnj'

describe('número CNJ', () => {
  it.each([
    '0001234-03.2026.8.26.0100',
    '1002345-63.2025.5.02.0001',
    '0800012-61.2027.4.03.8100',
    '5000001-48.2024.8.13.0024',
    '0000001-85.2026.1.00.0000',
  ])('aceita %s, válido também no prazos-service', (numero) => {
    expect(numeroValido(numero)).toBe(true)
  })

  it.each([
    ['dígito verificador errado', '0001234-04.2026.8.26.0100'],
    ['origem alterada', '1002345-63.2025.5.02.0002'],
    ['sem máscara', '00012340320268260100'],
    ['curto demais', '0001234-03.2026.8.26.010'],
  ])('recusa número com %s', (_caso, numero) => {
    expect(numeroValido(numero)).toBe(false)
  })

  it('calcula o dígito pelo módulo 97 da Resolução CNJ 65/2008', () => {
    expect(
      calcularDigitoVerificador({
        sequencial: '0001234',
        ano: '2026',
        segmento: '8',
        tribunal: '26',
        origem: '0100',
      }),
    ).toBe('03')
  })

  it('gera números válidos da Justiça Estadual de São Paulo no ano pedido', () => {
    for (let i = 0; i < 200; i++) {
      const numero = gerarNumero(2026)
      expect(numeroValido(numero), numero).toBe(true)
      expect(numero).toMatch(/^\d{7}-\d{2}\.2026\.8\.26\.\d{4}$/)
    }
  })

  it('gera número válido mesmo com sequencial e origem zerados', () => {
    const sempreZero = () => 0
    const numero = gerarNumero(2026, sempreZero)
    expect(numero.startsWith('0000000-')).toBe(true)
    expect(numeroValido(numero)).toBe(true)
  })
})
