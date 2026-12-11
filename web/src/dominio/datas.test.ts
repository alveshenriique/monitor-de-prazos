import { afterEach, describe, expect, it, vi } from 'vitest'
import { hojeNoFuso } from './datas'
import { urgenciaExibida } from './urgencia'

const SAO_PAULO = 'America/Sao_Paulo'

/** 22h30 de 11 de dezembro em São Paulo, que já é 12 de dezembro em UTC e em Tóquio. */
const NOITE_EM_SAO_PAULO = new Date('2026-12-12T01:30:00Z')

describe('dia de hoje no fuso dos prazos', () => {
  afterEach(() => {
    vi.unstubAllEnvs()
  })

  it.each(['Asia/Tokyo', 'UTC', 'America/Sao_Paulo', 'Pacific/Honolulu'])(
    'usa o dia de São Paulo com a máquina no fuso %s',
    (fusoDaMaquina) => {
      vi.stubEnv('TZ', fusoDaMaquina)

      expect(hojeNoFuso(SAO_PAULO, NOITE_EM_SAO_PAULO)).toBe('2026-12-11')
    },
  )

  it('vira o dia à meia-noite de São Paulo, e não à meia-noite da máquina', () => {
    vi.stubEnv('TZ', 'Asia/Tokyo')

    expect(hojeNoFuso(SAO_PAULO, new Date('2026-12-12T02:59:59Z'))).toBe('2026-12-11')
    expect(hojeNoFuso(SAO_PAULO, new Date('2026-12-12T03:00:00Z'))).toBe('2026-12-12')
  })

  it('mostra vence hoje para o prazo de 11/12 às 22h30 de São Paulo, com a máquina em Tóquio', () => {
    vi.stubEnv('TZ', 'Asia/Tokyo')

    const hoje = hojeNoFuso(SAO_PAULO, NOITE_EM_SAO_PAULO)

    expect(urgenciaExibida('2026-12-11', hoje).urgencia).toBe('VENCE_HOJE')
  })
})
