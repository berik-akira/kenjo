import { useState } from 'react'
import { useParams } from 'react-router-dom'
import { ApiError } from '@/api/client'
import { api } from '@/api/endpoints'
import type { LoyaltyLevel } from '@/api/types'
import { useApi } from '@/hooks/useApi'
import { formatDateTime, formatMinutes, formatMoney, tengeToMinor } from '@/lib/format'
import { SESSION_CHIPS, SESSION_LABELS } from '@/components/status'
import { Chip, EmptyState, ErrorBanner, Modal, PageHeader, Spinner } from '@/components/ui'

const LEVELS: LoyaltyLevel[] = ['BASE', 'SILVER', 'GOLD']

export function CustomerPage() {
  const { customerId: rawId } = useParams()
  const customerId = Number(rawId)

  const customer = useApi(() => api.customers.get(customerId), [customerId])
  const transactions = useApi(() => api.customers.transactions(customerId), [customerId])
  const sessions = useApi(() => api.customers.sessions(customerId), [customerId])

  const [depositOpen, setDepositOpen] = useState(false)

  if (customer.loading) return <Spinner />
  if (customer.error) return <ErrorBanner message={customer.error.message} onRetry={customer.reload} />
  if (!customer.data) return <EmptyState title="Клиент не найден" />

  const c = customer.data

  function refreshAll() {
    customer.reload()
    transactions.reload()
  }

  return (
    <>
      <PageHeader
        title={c.login}
        subtitle={c.phone ?? 'Телефон не указан'}
        actions={
          <button type="button" className="btn-primary" onClick={() => setDepositOpen(true)}>
            Пополнить
          </button>
        }
      />

      <div className="mb-5 grid gap-4 sm:grid-cols-3">
        <div className="card p-4">
          <p className="text-xs uppercase tracking-wide text-slate-500">Баланс</p>
          <p
            className={`mt-1 font-mono text-2xl ${c.balanceMinor <= 0 ? 'text-rose-300' : 'text-emerald-300'}`}
          >
            {formatMoney(c.balanceMinor)}
          </p>
        </div>
        <div className="card p-4">
          <p className="text-xs uppercase tracking-wide text-slate-500">Уровень</p>
          <select
            className="input mt-1"
            value={c.loyaltyLevel}
            onChange={async (e) => {
              await api.customers.setLoyalty(c.id, e.target.value as LoyaltyLevel)
              customer.reload()
            }}
          >
            {LEVELS.map((level) => (
              <option key={level} value={level}>
                {level}
              </option>
            ))}
          </select>
        </div>
        <div className="card p-4">
          <p className="text-xs uppercase tracking-wide text-slate-500">Сессий всего</p>
          <p className="mt-1 font-mono text-2xl text-slate-200">{(sessions.data ?? []).length}</p>
        </div>
      </div>

      <div className="grid gap-5 lg:grid-cols-2">
        <section className="card overflow-hidden">
          <h2 className="border-b border-ink-600 px-4 py-3 text-sm font-semibold text-white">
            Движение средств
          </h2>
          {transactions.loading ? (
            <Spinner />
          ) : (transactions.data?.content ?? []).length === 0 ? (
            <EmptyState title="Операций пока нет" />
          ) : (
            <table className="w-full">
              <tbody className="divide-y divide-ink-700">
                {(transactions.data?.content ?? []).map((tx) => (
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

        <section className="card overflow-hidden">
          <h2 className="border-b border-ink-600 px-4 py-3 text-sm font-semibold text-white">
            История сессий
          </h2>
          {sessions.loading ? (
            <Spinner />
          ) : (sessions.data ?? []).length === 0 ? (
            <EmptyState title="Сессий пока не было" />
          ) : (
            <table className="w-full">
              <tbody className="divide-y divide-ink-700">
                {(sessions.data ?? []).map((session) => (
                  <tr key={session.id}>
                    <td className="td">
                      <p className="text-slate-200">
                        ПК №{session.workstationNumber} · {session.tariffName}
                      </p>
                      <p className="text-xs text-slate-500">{formatDateTime(session.startedAt)}</p>
                    </td>
                    <td className="td text-right">
                      <Chip className={SESSION_CHIPS[session.status]}>
                        {SESSION_LABELS[session.status]}
                      </Chip>
                      <p className="mt-1 font-mono text-xs text-slate-400">
                        {formatMinutes(session.billedMinutes)} · {formatMoney(session.chargedMinor)}
                      </p>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </section>
      </div>

      <DepositDialog
        customerId={c.id}
        open={depositOpen}
        onClose={() => setDepositOpen(false)}
        onDone={refreshAll}
      />
    </>
  )
}

function DepositDialog({
  customerId,
  open,
  onClose,
  onDone,
}: {
  customerId: number
  open: boolean
  onClose: () => void
  onDone: () => void
}) {
  const [amount, setAmount] = useState('')
  const [comment, setComment] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const tenge = Number(amount)
  const valid = Number.isFinite(tenge) && tenge > 0

  async function submit() {
    setBusy(true)
    setError(null)
    try {
      // Пользователь вводит тенге, API принимает тиын.
      await api.customers.deposit(customerId, tengeToMinor(tenge), comment || null)
      onDone()
      onClose()
      setAmount('')
      setComment('')
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Не удалось пополнить')
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal open={open} onClose={onClose} title="Пополнение баланса">
      <div className="space-y-3">
        <div>
          <label className="label" htmlFor="amount">
            Сумма, ₸
          </label>
          <input
            id="amount"
            className="input"
            inputMode="decimal"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
          />
        </div>
        <div>
          <label className="label" htmlFor="comment">
            Комментарий
          </label>
          <input
            id="comment"
            className="input"
            value={comment}
            onChange={(e) => setComment(e.target.value)}
          />
        </div>

        {error && <ErrorBanner message={error} />}

        <div className="flex justify-end gap-2 pt-1">
          <button type="button" className="btn-ghost" onClick={onClose}>
            Отмена
          </button>
          <button type="button" className="btn-primary" disabled={busy || !valid} onClick={submit}>
            Пополнить
          </button>
        </div>
      </div>
    </Modal>
  )
}
