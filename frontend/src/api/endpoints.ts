import { request, type Credentials } from './client'
import type {
  Booking,
  Club,
  Customer,
  LoyaltyLevel,
  Occupancy,
  Page,
  Revenue,
  Session,
  Tariff,
  TariffType,
  Token,
  Tx,
  Workstation,
  WorkstationCreated,
  Zone,
} from './types'

export const api = {
  auth: {
    login: (login: string, password: string) =>
      // credentials: null — заголовок авторизации тут не нужен и мог бы помешать.
      request<Token>('POST', '/api/auth/login', { body: { login, password }, credentials: null }),
    me: () => request<Customer>('GET', '/api/auth/me'),
    /** У Basic нет своего эндпоинта проверки — дёргаем защищённый список. */
    verifyAdmin: (clubId: number, credentials: Credentials) =>
      request<Workstation[]>('GET', `/api/clubs/${clubId}/workstations`, { credentials }),
  },

  clubs: {
    create: (name: string, address: string | null) =>
      request<Club>('POST', '/api/clubs', { body: { name, address } }),
    get: (clubId: number) => request<Club>('GET', `/api/clubs/${clubId}`),
  },

  workstations: {
    list: (clubId: number) => request<Workstation[]>('GET', `/api/clubs/${clubId}/workstations`),
    get: (id: number) => request<Workstation>('GET', `/api/workstations/${id}`),
    create: (clubId: number, number: number, zone: Zone) =>
      request<WorkstationCreated>('POST', `/api/clubs/${clubId}/workstations`, {
        body: { number, zone },
      }),
    rotateToken: (id: number) =>
      request<WorkstationCreated>('POST', `/api/workstations/${id}/agent-token`),
    setMaintenance: (id: number, underMaintenance: boolean) =>
      request<Workstation>('POST', `/api/workstations/${id}/maintenance`, {
        body: { underMaintenance },
      }),
  },

  customers: {
    list: (clubId: number, search?: string) =>
      request<Customer[]>('GET', `/api/clubs/${clubId}/customers`, { query: { search } }),
    get: (id: number) => request<Customer>('GET', `/api/customers/${id}`),
    create: (clubId: number, login: string, phone: string | null, password: string) =>
      request<Customer>('POST', `/api/clubs/${clubId}/customers`, {
        body: { login, phone, password },
      }),
    deposit: (id: number, amountMinor: number, comment: string | null) =>
      request<Customer>('POST', `/api/customers/${id}/deposit`, { body: { amountMinor, comment } }),
    setLoyalty: (id: number, level: LoyaltyLevel) =>
      request<Customer>('POST', `/api/customers/${id}/loyalty`, { body: { level } }),
    transactions: (id: number, page = 0, size = 50) =>
      request<Page<Tx>>('GET', `/api/customers/${id}/transactions`, { query: { page, size } }),
    sessions: (id: number) => request<Session[]>('GET', `/api/customers/${id}/sessions`),
    bookings: (id: number) => request<Booking[]>('GET', `/api/customers/${id}/bookings`),
  },

  tariffs: {
    list: (clubId: number) => request<Tariff[]>('GET', `/api/clubs/${clubId}/tariffs`),
    create: (clubId: number, payload: CreateTariffPayload) =>
      request<Tariff>('POST', `/api/clubs/${clubId}/tariffs`, { body: payload }),
    deactivate: (id: number) => request<Tariff>('DELETE', `/api/tariffs/${id}`),
  },

  sessions: {
    /** Незакрытые сессии, включая паузы — машина под ними всё ещё занята. */
    open: () => request<Session[]>('GET', '/api/sessions/open'),
    get: (id: number) => request<Session>('GET', `/api/sessions/${id}`),
    start: (workstationId: number, customerId: number, tariffId: number) =>
      request<Session>('POST', '/api/sessions', { body: { workstationId, customerId, tariffId } }),
    stop: (id: number) => request<Session>('POST', `/api/sessions/${id}/stop`),
    pause: (id: number) => request<Session>('POST', `/api/sessions/${id}/pause`),
    resume: (id: number) => request<Session>('POST', `/api/sessions/${id}/resume`),
  },

  bookings: {
    get: (id: number) => request<Booking>('GET', `/api/bookings/${id}`),
    between: (from: string, to: string) =>
      request<Booking[]>('GET', '/api/bookings', { query: { from, to } }),
    create: (workstationId: number, customerId: number, startsAt: string, endsAt: string) =>
      request<Booking>('POST', '/api/bookings', {
        body: { workstationId, customerId, startsAt, endsAt },
      }),
    cancel: (id: number) => request<Booking>('POST', `/api/bookings/${id}/cancel`),
    fulfill: (id: number) => request<Booking>('POST', `/api/bookings/${id}/fulfill`),
  },

  reports: {
    revenue: (clubId: number, from: string, to: string) =>
      request<Revenue>('GET', `/api/clubs/${clubId}/reports/revenue`, { query: { from, to } }),
    occupancy: (clubId: number) =>
      request<Occupancy>('GET', `/api/clubs/${clubId}/reports/occupancy`),
  },
}

export interface CreateTariffPayload {
  name: string
  type: TariffType
  zone: Zone
  priceMinorPerHour: number | null
  packageMinutes: number | null
  packagePriceMinor: number | null
  activeFrom: string | null
  activeTo: string | null
}
