import { useState } from 'react'
import { api } from '@/api/endpoints'
import type { WorkstationStatus } from '@/api/types'
import { useApi } from '@/hooks/useApi'
import { getClubId } from '@/lib/club'
import { formatMoney } from '@/lib/format'
import { WORKSTATION_TONES } from '@/components/status'
import { ErrorBanner, PageHeader, Spinner } from '@/components/ui'

function startOfToday(): string {
  const d = new Date()
  d.setHours(0, 0, 0, 0)
  return d.toISOString().slice(0, 10)
}

export function ReportsPage() {
  const clubId = getClubId()
  const [from, setFrom] = useState(startOfToday)
  const [to, setTo] = useState(startOfToday)

  // В API уходят абсолютные моменты: начало первого дня и конец последнего.
  const fromIso = new Date(`${from}T00:00:00`).toISOString()
  const toIso = new Date(`${to}T23:59:59`).toISOString()

  const revenue = useApi(() => api.reports.revenue(clubId, fromIso, toIso), [clubId, fromIso, toIso])
  const occupancy = useApi(() => api.reports.occupancy(clubId), [clubId], { pollMs: 15000 })

  return (
    <>
      <PageHeader title="Отчёты" subtitle="Выручка и загрузка зала" />

      <div className="card mb-5 p-4">
        <div className="flex flex-wrap items-end gap-3">
          <div>
            <label className="label" htmlFor="from">
              С
            </label>
            <input
              id="from"
              type="date"
              className="input"
              value={from}
              onChange={(e) => setFrom(e.target.value)}
            />
          </div>
          <div>
            <label className="label" htmlFor="to">
              По
            </label>
            <input
              id="to"
              type="date"
              className="input"
              value={to}
              onChange={(e) => setTo(e.target.value)}
            />
          </div>
        </div>

        <div className="mt-4 border-t border-ink-600 pt-4">
          <p className="text-xs uppercase tracking-wide text-slate-500">Выручка за период</p>
          {revenue.loading ? (
            <Spinner />
          ) : revenue.error ? (
            <ErrorBanner message={revenue.error.message} onRetry={revenue.reload} />
          ) : (
            <p className="mt-1 font-mono text-3xl text-emerald-300">
              {formatMoney(revenue.data?.revenueMinor ?? 0)}
            </p>
          )}
        </div>
      </div>

      <div className="card p-4">
        <h2 className="mb-3 text-sm font-semibold text-white">Загрузка зала</h2>
        {occupancy.loading ? (
          <Spinner />
        ) : occupancy.error ? (
          <ErrorBanner message={occupancy.error.message} onRetry={occupancy.reload} />
        ) : (
          <div className="space-y-2">
            {(Object.keys(WORKSTATION_TONES) as WorkstationStatus[]).map((status) => {
              const count = occupancy.data?.counts[status] ?? 0
              const total = occupancy.data?.total ?? 0
              const percent = total === 0 ? 0 : Math.round((count / total) * 100)
              return (
                <div key={status}>
                  <div className="mb-1 flex justify-between text-xs">
                    <span className="text-slate-400">{WORKSTATION_TONES[status].label}</span>
                    <span className="font-mono text-slate-300">
                      {count} / {total}
                    </span>
                  </div>
                  <div className="h-2 overflow-hidden rounded-full bg-ink-700">
                    <div
                      className={`h-full ${WORKSTATION_TONES[status].dot}`}
                      style={{ width: `${percent}%` }}
                    />
                  </div>
                </div>
              )
            })}
          </div>
        )}
      </div>
    </>
  )
}
