import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ApiError } from '@/api/client'
import { api } from '@/api/endpoints'
import { useApi, useTicker } from '@/hooks/useApi'
import { elapsedMinutes, formatDateTime, formatMinutes, formatMoney } from '@/lib/format'
import { SESSION_CHIPS, SESSION_LABELS } from '@/components/status'
import { Chip, EmptyState, ErrorBanner, PageHeader, Spinner } from '@/components/ui'

export function SessionsPage() {
  const now = useTicker()
  const sessions = useApi(() => api.sessions.open(), [], { pollMs: 5000 })
  const [error, setError] = useState<string | null>(null)
  const [busyId, setBusyId] = useState<number | null>(null)

  async function act(id: number, action: () => Promise<unknown>) {
    setBusyId(id)
    setError(null)
    try {
      await action()
      sessions.reload()
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Не удалось выполнить действие')
    } finally {
      setBusyId(null)
    }
  }

  if (sessions.loading) return <Spinner label="Загружаем сессии" />
  if (sessions.error) return <ErrorBanner message={sessions.error.message} onRetry={sessions.reload} />

  const rows = sessions.data ?? []

  return (
    <>
      <PageHeader
        title="Открытые сессии"
        subtitle={`Занято машин: ${rows.length}, из них на паузе: ${rows.filter((s) => s.status === 'PAUSED').length}`}
      />

      {error && (
        <div className="mb-4">
          <ErrorBanner message={error} />
        </div>
      )}

      <div className="card overflow-hidden">
        {rows.length === 0 ? (
          <EmptyState title="Сейчас никто не играет" hint="Запустите сессию на странице «Зал»" />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="border-b border-ink-600 bg-ink-700/40">
                <tr>
                  <th className="th">ПК</th>
                  <th className="th">Клиент</th>
                  <th className="th">Тариф</th>
                  <th className="th">Начало</th>
                  <th className="th">В игре</th>
                  <th className="th">Списано</th>
                  <th className="th">Статус</th>
                  <th className="th" />
                </tr>
              </thead>
              <tbody className="divide-y divide-ink-700">
                {rows.map((session) => (
                  <tr key={session.id} className="hover:bg-ink-700/30">
                    <td className="td font-mono">№{session.workstationNumber}</td>
                    <td className="td">
                      <Link
                        to={`/customers/${session.customerId}`}
                        className="text-accent-soft hover:underline"
                      >
                        {session.customerLogin}
                      </Link>
                    </td>
                    <td className="td text-slate-400">{session.tariffName}</td>
                    <td className="td text-slate-400">{formatDateTime(session.startedAt)}</td>
                    <td className="td font-mono">
                      {formatMinutes(elapsedMinutes(session.startedAt, now))}
                    </td>
                    <td className="td font-mono">{formatMoney(session.chargedMinor)}</td>
                    <td className="td">
                      <Chip className={SESSION_CHIPS[session.status]}>
                        {SESSION_LABELS[session.status]}
                      </Chip>
                    </td>
                    <td className="td">
                      <div className="flex justify-end gap-2">
                        {session.status === 'ACTIVE' ? (
                          <button
                            type="button"
                            className="btn-ghost !py-1"
                            disabled={busyId === session.id}
                            onClick={() => act(session.id, () => api.sessions.pause(session.id))}
                          >
                            Пауза
                          </button>
                        ) : (
                          <button
                            type="button"
                            className="btn-ghost !py-1"
                            disabled={busyId === session.id}
                            onClick={() => act(session.id, () => api.sessions.resume(session.id))}
                          >
                            Продолжить
                          </button>
                        )}
                        <button
                          type="button"
                          className="btn-danger !py-1"
                          disabled={busyId === session.id}
                          onClick={() => act(session.id, () => api.sessions.stop(session.id))}
                        >
                          Завершить
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </>
  )
}
