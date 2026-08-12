import { useState } from 'react'
import { ApiError } from '@/api/client'
import { api } from '@/api/endpoints'
import { useApi } from '@/hooks/useApi'
import { getClubId } from '@/lib/club'
import { formatDateTime, toLocalInputValue } from '@/lib/format'
import { BOOKING_CHIPS, BOOKING_LABELS } from '@/components/status'
import { Chip, EmptyState, ErrorBanner, Modal, PageHeader, Spinner } from '@/components/ui'

function todayRange(): { from: string; to: string } {
  const start = new Date()
  start.setHours(0, 0, 0, 0)
  const end = new Date(start)
  end.setDate(end.getDate() + 7)
  return { from: start.toISOString(), to: end.toISOString() }
}

export function BookingsPage() {
  const [range] = useState(todayRange)
  const [dialogOpen, setDialogOpen] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const bookings = useApi(() => api.bookings.between(range.from, range.to), [range.from, range.to])

  async function act(action: () => Promise<unknown>) {
    setError(null)
    try {
      await action()
      bookings.reload()
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Не удалось выполнить действие')
    }
  }

  return (
    <>
      <PageHeader
        title="Брони"
        subtitle="Активные на ближайшую неделю"
        actions={
          <button type="button" className="btn-primary" onClick={() => setDialogOpen(true)}>
            Новая бронь
          </button>
        }
      />

      {error && (
        <div className="mb-4">
          <ErrorBanner message={error} />
        </div>
      )}

      <div className="card overflow-hidden">
        {bookings.loading ? (
          <Spinner />
        ) : (bookings.data ?? []).length === 0 ? (
          <EmptyState title="Броней на этот период нет" />
        ) : (
          <table className="w-full">
            <thead className="border-b border-ink-600 bg-ink-700/40">
              <tr>
                <th className="th">ПК</th>
                <th className="th">Клиент</th>
                <th className="th">Начало</th>
                <th className="th">Конец</th>
                <th className="th">Статус</th>
                <th className="th" />
              </tr>
            </thead>
            <tbody className="divide-y divide-ink-700">
              {(bookings.data ?? []).map((booking) => (
                <tr key={booking.id} className="hover:bg-ink-700/30">
                  <td className="td font-mono">№{booking.workstationNumber}</td>
                  <td className="td">{booking.customerLogin}</td>
                  <td className="td text-slate-400">{formatDateTime(booking.startsAt)}</td>
                  <td className="td text-slate-400">{formatDateTime(booking.endsAt)}</td>
                  <td className="td">
                    <Chip className={BOOKING_CHIPS[booking.status]}>
                      {BOOKING_LABELS[booking.status]}
                    </Chip>
                  </td>
                  <td className="td">
                    <div className="flex justify-end gap-2">
                      <button
                        type="button"
                        className="btn-ghost !py-1"
                        onClick={() => act(() => api.bookings.fulfill(booking.id))}
                      >
                        Пришёл
                      </button>
                      <button
                        type="button"
                        className="btn-danger !py-1"
                        onClick={() => act(() => api.bookings.cancel(booking.id))}
                      >
                        Отменить
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      <CreateBookingDialog
        open={dialogOpen}
        onClose={() => setDialogOpen(false)}
        onCreated={bookings.reload}
      />
    </>
  )
}

function CreateBookingDialog({
  open,
  onClose,
  onCreated,
}: {
  open: boolean
  onClose: () => void
  onCreated: () => void
}) {
  const clubId = getClubId()
  const workstations = useApi(() => api.workstations.list(clubId), [clubId], { skip: !open })
  const customers = useApi(() => api.customers.list(clubId), [clubId], { skip: !open })

  const defaultStart = new Date(Date.now() + 60 * 60 * 1000)
  const defaultEnd = new Date(defaultStart.getTime() + 2 * 60 * 60 * 1000)

  const [workstationId, setWorkstationId] = useState('')
  const [customerId, setCustomerId] = useState('')
  const [startsAt, setStartsAt] = useState(() => toLocalInputValue(defaultStart))
  const [endsAt, setEndsAt] = useState(() => toLocalInputValue(defaultEnd))
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit() {
    setBusy(true)
    setError(null)
    try {
      await api.bookings.create(
        Number(workstationId),
        Number(customerId),
        new Date(startsAt).toISOString(),
        new Date(endsAt).toISOString(),
      )
      onCreated()
      onClose()
    } catch (e) {
      const apiError = e instanceof ApiError ? e : null
      setError(
        apiError?.status === 409
          ? 'Этот ПК уже забронирован на пересекающееся время'
          : (apiError?.message ?? 'Не удалось создать бронь'),
      )
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal open={open} onClose={onClose} title="Новая бронь">
      <div className="space-y-3">
        <div>
          <label className="label" htmlFor="b-ws">
            Машина
          </label>
          <select
            id="b-ws"
            className="input"
            value={workstationId}
            onChange={(e) => setWorkstationId(e.target.value)}
          >
            <option value="">— выберите —</option>
            {(workstations.data ?? []).map((w) => (
              <option key={w.id} value={w.id}>
                №{w.number} · {w.zone}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="label" htmlFor="b-customer">
            Клиент
          </label>
          <select
            id="b-customer"
            className="input"
            value={customerId}
            onChange={(e) => setCustomerId(e.target.value)}
          >
            <option value="">— выберите —</option>
            {(customers.data ?? []).map((c) => (
              <option key={c.id} value={c.id}>
                {c.login}
              </option>
            ))}
          </select>
        </div>

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label" htmlFor="b-from">
              Начало
            </label>
            <input
              id="b-from"
              type="datetime-local"
              className="input"
              value={startsAt}
              onChange={(e) => setStartsAt(e.target.value)}
            />
          </div>
          <div>
            <label className="label" htmlFor="b-to">
              Конец
            </label>
            <input
              id="b-to"
              type="datetime-local"
              className="input"
              value={endsAt}
              onChange={(e) => setEndsAt(e.target.value)}
            />
          </div>
        </div>
        <p className="text-xs text-slate-500">Минимум 30 минут, максимум 12 часов.</p>

        {error && <ErrorBanner message={error} />}

        <div className="flex justify-end gap-2 pt-1">
          <button type="button" className="btn-ghost" onClick={onClose}>
            Отмена
          </button>
          <button
            type="button"
            className="btn-primary"
            disabled={busy || !workstationId || !customerId}
            onClick={submit}
          >
            Забронировать
          </button>
        </div>
      </div>
    </Modal>
  )
}
