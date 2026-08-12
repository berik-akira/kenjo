import type { BookingStatus, SessionStatus, WorkstationStatus, Zone } from '@/api/types'

interface Tone {
  label: string
  /** Классы для «таблетки» статуса. */
  chip: string
  /** Заливка и рамка плитки на карте зала. */
  tile: string
  dot: string
}

export const WORKSTATION_TONES: Record<WorkstationStatus, Tone> = {
  FREE: {
    label: 'Свободен',
    chip: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
    tile: 'border-emerald-500/40 bg-emerald-500/10 hover:border-emerald-400',
    dot: 'bg-emerald-400',
  },
  BUSY: {
    label: 'Занят',
    chip: 'bg-violet-500/15 text-violet-300 border-violet-500/30',
    tile: 'border-violet-500/50 bg-violet-500/15 hover:border-violet-400',
    dot: 'bg-violet-400',
  },
  LOCKED: {
    label: 'Заблокирован',
    chip: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
    tile: 'border-amber-500/40 bg-amber-500/10 hover:border-amber-400',
    dot: 'bg-amber-400',
  },
  OFFLINE: {
    label: 'Не на связи',
    chip: 'bg-slate-500/15 text-slate-400 border-slate-500/30',
    tile: 'border-ink-500 bg-ink-700/60 hover:border-ink-400',
    dot: 'bg-slate-500',
  },
  MAINTENANCE: {
    label: 'Обслуживание',
    chip: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
    tile: 'border-rose-500/40 bg-rose-500/10 hover:border-rose-400',
    dot: 'bg-rose-400',
  },
}

export const SESSION_LABELS: Record<SessionStatus, string> = {
  ACTIVE: 'Идёт',
  PAUSED: 'Пауза',
  FINISHED: 'Завершена',
}

export const SESSION_CHIPS: Record<SessionStatus, string> = {
  ACTIVE: 'bg-violet-500/15 text-violet-300 border-violet-500/30',
  PAUSED: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
  FINISHED: 'bg-slate-500/15 text-slate-400 border-slate-500/30',
}

export const BOOKING_LABELS: Record<BookingStatus, string> = {
  ACTIVE: 'Активна',
  CANCELLED: 'Отменена',
  FULFILLED: 'Исполнена',
  EXPIRED: 'Просрочена',
}

export const BOOKING_CHIPS: Record<BookingStatus, string> = {
  ACTIVE: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  CANCELLED: 'bg-slate-500/15 text-slate-400 border-slate-500/30',
  FULFILLED: 'bg-violet-500/15 text-violet-300 border-violet-500/30',
  EXPIRED: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
}

export const ZONE_LABELS: Record<Zone, string> = {
  STANDARD: 'Стандарт',
  VIP: 'VIP',
  PS5: 'PS5',
  BOOTCAMP: 'Bootcamp',
}

export const ZONE_ORDER: Zone[] = ['STANDARD', 'VIP', 'BOOTCAMP', 'PS5']
