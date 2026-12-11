/**
 * Endereços das APIs e fuso, vindos das variáveis de ambiente do Vite no build. Os valores padrão servem ao
 * ambiente local do infra/docker-compose.yml.
 */
function semBarraFinal(endereco: string): string {
  return endereco.replace(/\/+$/, '')
}

export const config = {
  apiPrazos: semBarraFinal(import.meta.env.VITE_API_PRAZOS_URL ?? 'http://localhost:8081'),
  apiNotificacao: semBarraFinal(
    import.meta.env.VITE_API_NOTIFICACAO_URL ?? 'http://localhost:8082',
  ),
  fusoHorario: import.meta.env.VITE_FUSO_HORARIO ?? 'America/Sao_Paulo',
} as const
