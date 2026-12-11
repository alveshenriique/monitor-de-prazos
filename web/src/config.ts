/**
 * Endereços das APIs e fuso, vindos das variáveis de ambiente do Vite no build. Os valores padrão servem ao
 * ambiente local do infra/docker-compose.yml. Uma variável vazia vale como ausente.
 */
function valor(lido: string | undefined, padrao: string): string {
  const limpo = lido?.trim()
  return limpo ? limpo : padrao
}

function semBarraFinal(endereco: string): string {
  return endereco.replace(/\/+$/, '')
}

export const config = {
  apiPrazos: semBarraFinal(valor(import.meta.env.VITE_API_PRAZOS_URL, 'http://localhost:8081')),
  apiNotificacao: semBarraFinal(
    valor(import.meta.env.VITE_API_NOTIFICACAO_URL, 'http://localhost:8082'),
  ),
  /** O dia de hoje, e com ele a urgência exibida, segue este fuso, e não o da máquina. */
  fusoHorario: valor(import.meta.env.VITE_FUSO_HORARIO, 'America/Sao_Paulo'),
} as const
