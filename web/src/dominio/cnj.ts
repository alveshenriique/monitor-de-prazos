/**
 * Número único de processo da Resolução CNJ 65/2008: NNNNNNN-DD.AAAA.J.TR.OOOO. O dígito verificador DD é
 * calculado pelo módulo 97 da norma ISO 7064, a mesma regra conferida pelo prazos-service.
 */

const FORMATO = /^(\d{7})-(\d{2})\.(\d{4})\.(\d)\.(\d{2})\.(\d{4})$/

export interface PartesDoNumero {
  sequencial: string
  ano: string
  segmento: string
  tribunal: string
  origem: string
}

/** Resto da divisão por 97 de um número com qualquer quantidade de dígitos, dígito a dígito. */
function restoModulo97(digitos: string): number {
  let resto = 0
  for (const digito of digitos) {
    resto = (resto * 10 + Number(digito)) % 97
  }
  return resto
}

export function calcularDigitoVerificador(partes: PartesDoNumero): string {
  const { sequencial, ano, segmento, tribunal, origem } = partes
  const resto = restoModulo97(`${sequencial}${ano}${segmento}${tribunal}${origem}00`)
  return String(98 - resto).padStart(2, '0')
}

export function formatarNumero(partes: PartesDoNumero): string {
  const { sequencial, ano, segmento, tribunal, origem } = partes
  return `${sequencial}-${calcularDigitoVerificador(partes)}.${ano}.${segmento}.${tribunal}.${origem}`
}

export function numeroValido(numero: string): boolean {
  const partes = FORMATO.exec(numero.trim())
  if (!partes) return false
  const [, sequencial = '', digito, ano = '', segmento = '', tribunal = '', origem = ''] = partes
  return calcularDigitoVerificador({ sequencial, ano, segmento, tribunal, origem }) === digito
}

function digitosAleatorios(quantidade: number, aleatorio: () => number): string {
  let digitos = ''
  for (let i = 0; i < quantidade; i++) {
    digitos += String(Math.floor(aleatorio() * 10))
  }
  return digitos
}

/**
 * Número válido de um processo da Justiça Estadual de São Paulo, segmento 8 e tribunal 26, com sequencial e
 * origem aleatórios.
 */
export function gerarNumero(ano: number, aleatorio: () => number = Math.random): string {
  return formatarNumero({
    sequencial: digitosAleatorios(7, aleatorio),
    ano: String(ano),
    segmento: '8',
    tribunal: '26',
    origem: digitosAleatorios(4, aleatorio),
  })
}
