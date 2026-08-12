import { useMemo, useState } from 'react'
import { ApiError } from '@/api/client'
import { api } from '@/api/endpoints'
import type { Session, Workstation, WorkstationStatus } from '@/api/types'
import { useApi, useTicker } from '@/hooks/useApi'
import { getClubId } from '@/lib/club'
import { elapsedMinutes, formatMinutes, formatMoney } from '@/lib/format'
import { WORKSTATION_TONES, ZONE_LABELS, ZONE_ORDER } from '@/components/status'
import { Chip, ErrorBanner, PageHeader, Spinner } from '@/components/ui'
import { StartSessionDialog } from './StartSessionDialog'

const POLL_MS = 5000

export function FloorPage() {
  const clubId = getClubId()
  const now = useTicker()

  const workstations = useApi(() => api.workstations.list(clubId), [clubId], { pollMs: POLL_MS })
  const sessions = useApi(() => api.sessions.open(), [clubId], { pollMs: POLL_MS })

  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [dialogOpen, setDialogOpen] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const sessionByWorkstation = useMemo(() => {
    const map = new Map<number, Session>()
    for (const session of sessions.data ?? []) map.set(session.workstationId, session)
    return map
  }, [sessions.data])

  const zones = useMemo(() => {
    const all = workstations.data ?? []
    return ZONE_ORDER.map((zone) => ({
      zone,
      items: all.filter((w) => w.zone === zone).sort((a, b) => a.number - b.number),
    })).filter((group) => group.items.length > 0)
  }, [workstations.data])

  const counts = useMemo(() => {
    const acc = {} as Record<WorkstationStatus, number>
    for (const w of workstations.data ?? []) acc[w.status] = (acc[w.status] ?? 0) + 1
    return acc
  }, [workstations.data])

  const selected = (workstations.data ?? []).find((w) => w.id === selectedId) ?? null
  const selectedSession = selected ? (sessionByWorkstation.get(selected.id) ?? null) : null

  function refresh() {
    workstations.reload()
    sessions.reload()
  }

  async function act(action: () => Promise<unknown>) {
    setBusy(true)
    setActionError(null)
    try {
      await action()
      refresh()
    } catch (e) {
      setActionError(e instanceof ApiError ? e.message : 'Не удалось выполнить действие')
    } finally {
      setBusy(false)
    }
  }

  if (workstations.loading) return <Spinner label="Загружаем зал" />

  if (workstations.error) {
    return <ErrorBanner message={workstations.error.message} onRetry={workstations.reload} />
  }

  return (
    <>
      <PageHeader
        title="Зал"
        subtitle={`Клуб №${clubId} · обновление каждые ${POLL_MS / 1000} с`}
        actions={
          <button type="button" className="btn-ghost" onClick={refresh}>
            Обновить
          </button>
        }
      />

      <div className="mb-5 flex flex-wrap gap-2">
        {(Object.keys(WORKSTATION_TONES) as WorkstationStatus[]).map((status) => (
          <Chip key={status} className={WORKSTATION_TONES[status].chip}>
            {WORKSTATION_TONES[status].label}: {counts[status] ?? 0}
          </Chip>
        ))}
      </div>

      <div className="grid gap-5 lg:grid-cols-[1fr_320px]">
        <div className="space-y-6">
          {zones.length === 0 && (
            <div className="card p-10 text-center text-sm text-slate-400">
              В этом клубе ещё нет машин.
            </div>
          )}

          {zones.map((group) => (
            <section key={group.zone}>
              <h2 className="mb-2 text-xs font-semibold uppercase tracking-wider text-slate-500">
                {ZONE_LABELS[group.zone]} · {group.items.length}
              </h2>
              <div className="grid grid-cols-[repeat(auto-fill,minmax(112px,1fr))] gap-3">
                {group.items.map((workstation) => (
                  <WorkstationTile
                    key={workstation.id}
                    workstation={workstation}
                    session={sessionByWorkstation.get(workstation.id) ?? null}
                    now={now}
                    selected={workstation.id === selectedId}
                    onSelect={() => setSelectedId(workstation.id)}
                  />
                ))}
              </div>
            </section>
          ))}
        </div>

        <aside className="card h-fit p-4">
          {!selected ? (
            <p className="py-8 text-center text-sm text-slate-500">
              Выберите машину, чтобы управлять ей
            </p>
          ) : (
            <div className="space-y-4">
              <div>
                <div className="flex items-center justify-between">
                  <h2 className="text-lg font-semibold text-white">ПК №{selected.number}</h2>
                  <Chip className={WORKSTATION_TONES[selected.status].chip}>
                    {WORKSTATION_TONES[selected.status].label}
                  </Chip>
                </div>
                <p className="mt-1 text-xs text-slate-500">
                  {ZONE_LABELS[selected.zone]} · агент{' '}
                  {selected.agentOnline ? 'на связи' : 'не подключён'}
                </p>
              </div>

              {selectedSession && (
                <div className="rounded-lg border border-ink-600 bg-ink-700/50 p-3 text-sm">
                  <p className="font-medium text-white">{selectedSession.customerLogin}</p>
                  <p className="text-xs text-slate-400">{selectedSession.tariffName}</p>
                  <dl className="mt-2 space-y-1 text-xs">
                    <div className="flex justify-between">
                      <dt className="text-slate-500">В игре</dt>
                      <dd className="font-mono text-slate-200">
                        {formatMinutes(elapsedMinutes(selectedSession.startedAt, now))}
                      </dd>
                    </div>
                    <div className="flex justify-between">
                      <dt className="text-slate-500">Оплачено минут</dt>
                      <dd className="font-mono text-slate-200">{selectedSession.billedMinutes}</dd>
                    </div>
                    <div className="flex justify-between">
                      <dt className="text-slate-500">Списано</dt>
                      <dd className="font-mono text-slate-200">
                        {formatMoney(selectedSession.chargedMinor)}
                      </dd>
                    </div>
                  </dl>
                </div>
              )}

              {actionError && <ErrorBanner message={actionError} />}

              <div className="space-y-2">
                {!selectedSession && selected.status !== 'MAINTENANCE' && (
                  <button
                    type="button"
                    className="btn-primary w-full"
                    onClick={() => setDialogOpen(true)}
                  >
                    Начать сессию
                  </button>
                )}

                {selectedSession?.status === 'ACTIVE' && (
                  <button
                    type="button"
                    className="btn-ghost w-full"
                    disabled={busy}
                    onClick={() => act(() => api.sessions.pause(selectedSession.id))}
                  >
                    Пауза
                  </button>
                )}

                {selectedSession?.status === 'PAUSED' && (
                  <button
                    type="button"
                    className="btn-primary w-full"
                    disabled={busy}
                    onClick={() => act(() => api.sessions.resume(selectedSession.id))}
                  >
                    Продолжить
                  </button>
                )}

                {selectedSession && (
                  <button
                    type="button"
                    className="btn-danger w-full"
                    disabled={busy}
                    onClick={() => act(() => api.sessions.stop(selectedSession.id))}
                  >
                    Завершить сессию
                  </button>
                )}

                {!selectedSession && (
                  <button
                    type="button"
                    className="btn-ghost w-full"
                    disabled={busy}
                    onClick={() =>
                      act(() =>
                        api.workstations.setMaintenance(
                          selected.id,
                          selected.status !== 'MAINTENANCE',
                        ),
                      )
                    }
                  >
                    {selected.status === 'MAINTENANCE'
                      ? 'Вернуть в работу'
                      : 'Отправить на обслуживание'}
                  </button>
                )}
              </div>
            </div>
          )}
        </aside>
      </div>

      {selected && (
        <StartSessionDialog
          workstation={selected}
          open={dialogOpen}
          onClose={() => setDialogOpen(false)}
          onStarted={refresh}
        />
      )}
    </>
  )
}

function WorkstationTile({
  workstation,
  session,
  now,
  selected,
  onSelect,
}: {
  workstation: Workstation
  session: Session | null
  now: number
  selected: boolean
  onSelect: () => void
}) {
  const tone = WORKSTATION_TONES[workstation.status]

  return (
    <button
      type="button"
      onClick={onSelect}
      aria-pressed={selected}
      className={`relative rounded-xl border p-3 text-left transition ${tone.tile} ${
        selected ? 'ring-2 ring-accent ring-offset-2 ring-offset-ink-900' : ''
      }`}
    >
      <div className="flex items-center justify-between">
        <span className="font-mono text-lg font-semibold text-white">{workstation.number}</span>
        <span
          className={`h-2 w-2 rounded-full ${tone.dot}`}
          title={workstation.agentOnline ? 'Агент на связи' : 'Агент не подключён'}
        />
      </div>

      {session ? (
        <div className="mt-2">
          <p className="truncate text-xs font-medium text-slate-200">{session.customerLogin}</p>
          <p className="font-mono text-[11px] text-slate-400">
            {formatMinutes(elapsedMinutes(session.startedAt, now))}
          </p>
        </div>
      ) : (
        <p className="mt-2 text-[11px] text-slate-500">{tone.label}</p>
      )}
    </button>
  )
}
