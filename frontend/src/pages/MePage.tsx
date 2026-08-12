import { api } from '@/api/endpoints'
import { useApi, useTicker } from '@/hooks/useApi'
import { useAuth } from '@/auth/AuthContext'
import { elapsedMinutes, formatDateTime, formatMinutes, formatMoney } from '@/lib/format'
import { BOOKING_CHIPS, BOOKING_LABELS, SESSION_CHIPS, SESSION_LABELS } from '@/components/status'
import { Chip, EmptyState, ErrorBanner, PageHeader, Spinner } from '@/components/ui'

/** Личный кабинет клиента. Всё через /api/auth/me и свои же эндпоинты. */
export function MePage() {
  const { credentials } = useAuth()
  const now = useTicker()
  const customerId = credentials?.kind === 'customer' ? credentials.customerId : null

  const me = useApi(() => api.auth.me(), [], { pollMs: 20000 })
  const sessions = useApi(() => api.customers.sessions(customerId ?? 0), [customerId], {
    skip: customerId === null,
  })
  const bookings = useApi(() => api.customers.bookings(customerId ?? 0), [customerId], {
    skip: customerId === null,
  })
  const transactions = useApi(() => api.customers.transactions(customerId ?? 0), [customerId], {
    skip: customerId === null,
  })

  if (me.loading) return <Spinner />
  if (me.error) return <ErrorBanner message={me.error.message} onRetry={me.reload} />
  if (!me.data) return <EmptyState title="Профиль недоступен" />

  const active = (sessions.data ?? []).find((s) => s.status !== 'FINISHED') ?? null

  return (
    <>
      <PageHeader title={me.data.login} subtitle="Личный кабинет" />

      <div className="mb-5 grid gap-4 sm:grid-cols-3">
        <div className="card p-4">
          <p className="text-xs uppercase tracking-wide text-slate-500">Баланс</p>
          <p
            className={`mt-1 font-mono text-3xl ${me.data.balanceMinor <= 0 ? 'text-rose-300' : 'text-emerald-300'}`}
          >
            {formatMoney(me.data.balanceMinor)}
          </p>
          {me.data.balanceMinor <= 0 && (
            <p className="mt-1 text-xs text-slate-500">Пополните счёт у администратора</p>
          )}
        </div>

        <div className="card p-4">
          <p className="text-xs uppercase tracking-wide text-slate-500">Уровень</p>
          <p className="mt-1 text-2xl text-slate-200">{me.data.loyaltyLevel}</p>
        </div>

        <div className="card p-4">
          <p className="text-xs uppercase tracking-wide text-slate-500">Сейчас</p>
          {active ? (
            <>
              <p className="mt-1 text-lg text-white">ПК №{active.workstationNumber}</p>
              <p className="font-mono text-sm text-slate-400">
                {formatMinutes(elapsedMinutes(active.startedAt, now))} · {active.tariffName}
              </p>
            </>
          ) : (
            <p className="mt-1 text-lg text-slate-500">Не в игре</p>
          )}
        </div>
      </div>

      <div className="grid gap-5 lg:grid-cols-2">
        <section className="card overflow-hidden">
          <h2 className="border-b border-ink-600 px-4 py-3 text-sm font-semibold text-white">
            Мои сессии
          </h2>
          {(sessions.data ?? []).length === 0 ? (
            <EmptyState title="Сессий пока не было" />
          ) : (
            <table className="w-full">
              <tbody className="divide-y divide-ink-700">
                {(sessions.data ?? []).slice(0, 15).map((session) => (
                  <tr key={session.id}>
                    <td className="td">
                      <p className="text-slate-200">ПК №{session.workstationNumber}</p>
                      <p className="text-xs text-slate-500">{formatDateTime(session.startedAt)}</p>
                    </td>
                    <td className="td text-right">
                      <Chip className={SESSION_CHIPS[session.status]}>
                        {SESSION_LABELS[session.status]}
                      </Chip>
                      <p className="mt-1 font-mono text-xs text-slate-400">
                        {formatMoney(session.chargedMinor)}
                      </p>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>

        <section className="card overflow-hidden">
          <h2 className="border-b border-ink-600 px-4 py-3 text-sm font-semibold text-white">
            Мои брони
          </h2>
          {(bookings.data ?? []).length === 0 ? (
            <EmptyState title="Броней нет" />
          ) : (
            <table className="w-full">
              <tbody className="divide-y divide-ink-700">
                {(bookings.data ?? []).slice(0, 15).map((booking) => (
                  <tr key={booking.id}>
                    <td className="td">
                      <p className="text-slate-200">ПК №{booking.workstationNumber}</p>
                      <p className="text-xs text-slate-500">
                        {formatDateTime(booking.startsAt)} — {formatDateTime(booking.endsAt)}
                      </p>
                    </td>
                    <td className="td text-right">
                      <Chip className={BOOKING_CHIPS[booking.status]}>
                        {BOOKING_LABELS[booking.status]}
                      </Chip>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      </div>

      <section className="card mt-5 overflow-hidden">
        <h2 className="border-b border-ink-600 px-4 py-3 text-sm font-semibold text-white">
          Движение средств
        </h2>
        {(transactions.data?.content ?? []).length === 0 ? (
          <EmptyState title="Операций пока нет" />
        ) : (
          <table className="w-full">
            <tbody className="divide-y divide-ink-700">
              {(transactions.data?.content ?? []).slice(0, 20).map((tx) => (
                <tr key={tx.id}>
                  <td className="td">
                    <p className="text-slate-200">{tx.type}</p>
                    <p className="text-xs text-slate-500">{formatDateTime(tx.createdAt)}</p>
                  </td>
                  <td
                    className={`td text-right font-mono ${tx.amountMinor > 0 ? 'text-emerald-300' : 'text-slate-300'}`}
                  >
                    {tx.amountMinor > 0 ? '+' : ''}
                    {formatMoney(tx.amountMinor)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </>
  )
}
