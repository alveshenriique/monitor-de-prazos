import { useEffect, useState } from 'react'

/** O valor só muda depois de ficar parado pelo tempo indicado, para a busca não disparar a cada tecla. */
export function useValorAtrasado<T>(valor: T, esperaMs: number): T {
  const [atrasado, setAtrasado] = useState(valor)
  useEffect(() => {
    const espera = setTimeout(() => {
      setAtrasado(valor)
    }, esperaMs)
    return () => {
      clearTimeout(espera)
    }
  }, [valor, esperaMs])
  return atrasado
}
