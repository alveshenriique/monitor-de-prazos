/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_PRAZOS_URL?: string
  readonly VITE_API_NOTIFICACAO_URL?: string
  readonly VITE_FUSO_HORARIO?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
