// Зеркало kz.kenjo.web.dto.Views / Requests на бэкенде.
// Расхождение здесь ловится только в рантайме, поэтому правим оба места вместе.

export type Zone = 'STANDARD' | 'VIP' | 'PS5' | 'BOOTCAMP'

export type WorkstationStatus = 'OFFLINE' | 'FREE' | 'BUSY' | 'LOCKED' | 'MAINTENANCE'

export type SessionStatus = 'ACTIVE' | 'PAUSED' | 'FINISHED'

export type BookingStatus = 'ACTIVE' | 'CANCELLED' | 'FULFILLED' | 'EXPIRED'

export type TariffType = 'HOURLY' | 'PACKAGE'

export type TxType = 'DEPOSIT' | 'SESSION_CHARGE' | 'REFUND' | 'BONUS' | 'CORRECTION'

export type LoyaltyLevel = 'BASE' | 'SILVER' | 'GOLD'

export interface Club {
  id: number
  name: string
  address: string | null
}

export interface Workstation {
  id: number
  number: number
  zone: Zone
  status: WorkstationStatus
  agentOnline: boolean
}

/** Возвращается только при создании машины и ротации — токен больше нигде не отдаётся. */
export interface WorkstationCreated {
  id: number
  number: number
  zone: Zone
  agentToken: string
}

export interface Customer {
  id: number
  login: string
  phone: string | null
  balanceMinor: number
  loyaltyLevel: LoyaltyLevel
}

export interface Tariff {
  id: number
  name: string
  type: TariffType
  zone: Zone
  priceMinorPerHour: number | null
  packageMinutes: number | null
  packagePriceMinor: number | null
  /** HH:mm:ss, местное время клуба. null — круглосуточно. */
  activeFrom: string | null
  activeTo: string | null
  active: boolean
}

export interface Session {
  id: number
  workstationId: number
  workstationNumber: number
  customerId: number
  customerLogin: string
  tariffId: number
  tariffName: string
  status: SessionStatus
  startedAt: string
  endedAt: string | null
  billedMinutes: number
  chargedMinor: number
}

export interface Booking {
  id: number
  workstationId: number
  workstationNumber: number
  customerId: number
  customerLogin: string
  startsAt: string
  endsAt: string
  status: BookingStatus
}

export interface Tx {
  id: number
  type: TxType
  /** Со знаком: пополнение > 0, списание < 0. */
  amountMinor: number
  sessionId: number | null
  comment: string | null
  createdAt: string
}

export interface Token {
  token: string
  expiresAt: string
  customerId: number
  login: string
}

export interface Revenue {
  from: string
  to: string
  revenueMinor: number
}

export interface Occupancy {
  counts: Partial<Record<WorkstationStatus, number>>
  total: number
}

/** Обрезанная страница Spring Data — берём только то, что нужно UI. */
export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface ApiErrorBody {
  error: string
  message: string
}
