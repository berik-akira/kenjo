/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Пусто в деве — запросы идут через прокси Vite на localhost:8080. */
  readonly VITE_API_BASE?: string
  readonly VITE_CLUB_ID?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
