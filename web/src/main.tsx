import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { App } from './App'
import './estilos/global.css'

const cliente = new QueryClient({
  defaultOptions: {
    queries: {
      // A conexão ao vivo mantém a lista atual; a busca periódica cobre a virada do dia no resumo.
      staleTime: 30_000,
      refetchInterval: 5 * 60_000,
      retry: 1,
    },
  },
})

const raiz = document.getElementById('root')
if (!raiz) {
  throw new Error('Elemento #root não encontrado no index.html.')
}

createRoot(raiz).render(
  <StrictMode>
    <QueryClientProvider client={cliente}>
      <App />
    </QueryClientProvider>
  </StrictMode>,
)
