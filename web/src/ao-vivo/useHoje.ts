import { useEffect, useState } from 'react'
import { config } from '../config'
import { hojeNoFuso, type DataIso } from '../dominio/datas'

const UM_MINUTO_MS = 60_000

/** O dia de hoje no fuso dos prazos, conferido a cada minuto para virar à meia-noite. */
export function useHoje(): DataIso {
  const [hoje, setHoje] = useState(() => hojeNoFuso(config.fusoHorario))
  useEffect(() => {
    const relogio = setInterval(() => {
      setHoje(hojeNoFuso(config.fusoHorario))
    }, UM_MINUTO_MS)
    return () => {
      clearInterval(relogio)
    }
  }, [])
  return hoje
}
