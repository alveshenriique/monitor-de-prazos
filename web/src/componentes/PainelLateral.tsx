import { useEffect, useId, useRef, type ReactNode } from 'react'
import botoes from '../estilos/botoes.module.css'
import estilos from './PainelLateral.module.css'

interface Props {
  titulo: string
  /** O detalhe usa a largura toda; o formulário, uma coluna mais estreita. */
  largura?: 'larga' | 'estreita'
  aoFechar: () => void
  children: ReactNode
}

/**
 * Painel que desliza da direita, em tela cheia no celular. Fecha com Esc, com o botão ou clicando fora, e
 * devolve o foco a quem o abriu.
 */
export function PainelLateral({ titulo, largura = 'larga', aoFechar, children }: Props) {
  const idDoTitulo = useId()
  const painel = useRef<HTMLDivElement>(null)

  useEffect(() => {
    const anterior = document.activeElement instanceof HTMLElement ? document.activeElement : null
    painel.current?.focus()
    const overflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.body.style.overflow = overflow
      anterior?.focus()
    }
  }, [])

  return (
    <div
      className={estilos.fundo}
      onMouseDown={(evento) => {
        if (evento.target === evento.currentTarget) aoFechar()
      }}
    >
      <div
        ref={painel}
        className={estilos.painel}
        data-largura={largura}
        role="dialog"
        aria-modal="true"
        aria-labelledby={idDoTitulo}
        tabIndex={-1}
        onKeyDown={(evento) => {
          if (evento.key === 'Escape') aoFechar()
        }}
      >
        <div className={estilos.topo}>
          <h2 id={idDoTitulo} className={estilos.titulo}>
            {titulo}
          </h2>
          <button type="button" className={botoes.secundario} onClick={aoFechar}>
            Fechar
          </button>
        </div>
        <div className={estilos.conteudo}>{children}</div>
      </div>
    </div>
  )
}
