import type { ApiErrorBody } from './types'

/**
 * Две схемы аутентификации, как на бэкенде: персонал ходит по Basic,
 * клиент — по Bearer с токеном из /api/auth/login.
 */
export type Credentials =
  | { kind: 'admin'; username: string; password: string }
  | { kind: 'customer'; token: string; customerId: number; login: string; expiresAt: string }

const STORAGE_KEY = 'kenjo.auth'
const BASE = import.meta.env.VITE_API_BASE ?? ''

/** Летит в window, когда сервер отверг сохранённые данные входа. */
export const UNAUTHORIZED_EVENT = 'kenjo:unauthorized'

export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
  ) {
    super(message)
    this.name = 'ApiError'
  }

  /** Токен протух или пароль сменили — интерфейсу надо вернуть на логин. */
  get isUnauthorized(): boolean {
    return this.status === 401
  }
}

export function loadCredentials(): Credentials | null {
  const raw = localStorage.getItem(STORAGE_KEY)
  if (!raw) return null
  try {
    const parsed = JSON.parse(raw) as Credentials
    // Просроченный токен незачем даже отправлять — сразу считаем, что входа нет.
    if (parsed.kind === 'customer' && new Date(parsed.expiresAt).getTime() <= Date.now()) {
      localStorage.removeItem(STORAGE_KEY)
      return null
    }
    return parsed
  } catch {
    localStorage.removeItem(STORAGE_KEY)
    return null
  }
}

export function saveCredentials(credentials: Credentials): void {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(credentials))
}

export function clearCredentials(): void {
  localStorage.removeItem(STORAGE_KEY)
}

/** btoa ломается на не-ASCII, а пароль вполне может быть кириллицей. */
function base64Utf8(value: string): string {
  const bytes = new TextEncoder().encode(value)
  let binary = ''
  bytes.forEach((b) => {
    binary += String.fromCharCode(b)
  })
  return btoa(binary)
}

function authHeader(credentials: Credentials | null): Record<string, string> {
  if (!credentials) return {}
  if (credentials.kind === 'admin') {
    return { Authorization: `Basic ${base64Utf8(`${credentials.username}:${credentials.password}`)}` }
  }
  return { Authorization: `Bearer ${credentials.token}` }
}

interface RequestOptions {
  body?: unknown
  query?: Record<string, string | number | undefined>
  /** Для логина, когда сохранённых данных ещё нет или они не подходят. */
  credentials?: Credentials | null
}

function buildUrl(path: string, query?: RequestOptions['query']): string {
  const url = `${BASE}${path}`
  if (!query) return url
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined && value !== '') params.set(key, String(value))
  }
  const qs = params.toString()
  return qs ? `${url}?${qs}` : url
}

export async function request<T>(
  method: 'GET' | 'POST' | 'DELETE',
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const credentials = options.credentials !== undefined ? options.credentials : loadCredentials()

  const headers: Record<string, string> = { ...authHeader(credentials) }
  if (options.body !== undefined) headers['Content-Type'] = 'application/json'

  const response = await fetch(buildUrl(path, options.query), {
    method,
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  })

  if (response.status === 204) return undefined as T

  const text = await response.text()
  const payload: unknown = text ? safeJson(text) : null

  if (!response.ok) {
    // Токен протух или пароль сменили: держать пользователя на экране,
    // где всё отвечает ошибкой, бессмысленно — сбрасываем вход.
    // Логин сюда не попадает: он ходит с credentials: null.
    if (response.status === 401 && credentials !== null) {
      clearCredentials()
      window.dispatchEvent(new Event(UNAUTHORIZED_EVENT))
    }
    throw toApiError(response.status, response.statusText, payload)
  }
  return payload as T
}

/**
 * Ответ без нашего JSON-конверта означает, что до обработчика ошибок бэкенда
 * дело не дошло: сервис лежит, упал прокси или вернулась HTML-страница ошибки.
 * Показывать в таком случае «500 Internal Server Error» бессмысленно.
 */
function toApiError(status: number, statusText: string, payload: unknown): ApiError {
  const body = payload as Partial<ApiErrorBody> | null
  const hasEnvelope = typeof body?.error === 'string' && typeof body?.message === 'string'

  if (hasEnvelope) {
    return new ApiError(status, body.error as string, body.message as string)
  }
  if (status >= 500) {
    return new ApiError(status, 'server_unavailable', 'Сервер недоступен')
  }
  if (status === 401) {
    return new ApiError(status, 'unauthorized', 'Нужно войти заново')
  }
  if (status === 403) {
    return new ApiError(status, 'forbidden', 'Недостаточно прав')
  }
  return new ApiError(status, 'unknown', `Ошибка ${status} ${statusText}`.trim())
}

function safeJson(text: string): unknown {
  try {
    return JSON.parse(text)
  } catch {
    return null
  }
}
