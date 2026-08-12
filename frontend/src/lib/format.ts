const MONEY = new Intl.NumberFormat('ru-KZ', {
  style: 'currency',
  currency: 'KZT',
  minimumFractionDigits: 0,
  maximumFractionDigits: 2,
})

const DATE_TIME = new Intl.DateTimeFormat('ru-RU', {
  day: '2-digit',
  month: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
})

const TIME = new Intl.DateTimeFormat('ru-RU', { hour: '2-digit', minute: '2-digit' })

/** Бэкенд везде оперирует тиын — делим на 100 ровно здесь и больше нигде. */
export function formatMoney(minor: number): string {
  return MONEY.format(minor / 100)
}

/** Для полей ввода: тенге от пользователя → тиын для API. */
export function tengeToMinor(tenge: number): number {
  return Math.round(tenge * 100)
}

export function formatDateTime(iso: string | null): string {
  if (!iso) return '—'
  return DATE_TIME.format(new Date(iso))
}

export function formatTime(iso: string | null): string {
  if (!iso) return '—'
  return TIME.format(new Date(iso))
}

/** 137 → «2 ч 17 мин». Для длительности сессий и пакетов. */
export function formatMinutes(minutes: number): string {
  if (minutes < 60) return `${minutes} мин`
  const hours = Math.floor(minutes / 60)
  const rest = minutes % 60
  return rest === 0 ? `${hours} ч` : `${hours} ч ${rest} мин`
}

/** Сколько прошло с начала сессии — считаем от startedAt, а не от billedMinutes. */
export function elapsedMinutes(startedAt: string, now: number = Date.now()): number {
  return Math.max(0, Math.floor((now - new Date(startedAt).getTime()) / 60000))
}

export function toLocalInputValue(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`
}
