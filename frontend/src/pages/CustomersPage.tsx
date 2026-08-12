import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ApiError } from '@/api/client'
import { api } from '@/api/endpoints'
import { useApi } from '@/hooks/useApi'
import { getClubId } from '@/lib/club'
import { formatMoney } from '@/lib/format'
import { EmptyState, ErrorBanner, Modal, PageHeader, Spinner } from '@/components/ui'

export function CustomersPage() {
  const clubId = getClubId()
  const [search, setSearch] = useState('')
  const [dialogOpen, setDialogOpen] = useState(false)

  const customers = useApi(() => api.customers.list(clubId, search), [clubId, search])

  return (
    <>
      <PageHeader
        title="Клиенты"
        subtitle="Регистрация и баланс"
        actions={
          <button type="button" className="btn-primary" onClick={() => setDialogOpen(true)}>
            Новый клиент
          </button>
        }
      />

      <input
        className="input mb-4 max-w-xs"
        placeholder="Поиск по логину"
        value={search}
        onChange={(e) => setSearch(e.target.value)}
      />

      {customers.error && <ErrorBanner message={customers.error.message} onRetry={customers.reload} />}

      <div className="card overflow-hidden">
        {customers.loading ? (
          <Spinner />
        ) : (customers.data ?? []).length === 0 ? (
          <EmptyState title="Клиентов не найдено" />
        ) : (
          <table className="w-full">
            <thead className="border-b border-ink-600 bg-ink-700/40">
              <tr>
                <th className="th">Логин</th>
                <th className="th">Телефон</th>
                <th className="th">Уровень</th>
                <th className="th">Баланс</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-ink-700">
              {(customers.data ?? []).map((customer) => (
                <tr key={customer.id} className="hover:bg-ink-700/30">
                  <td className="td">
                    <Link to={`/customers/${customer.id}`} className="text-accent-soft hover:underline">
                      {customer.login}
                    </Link>
                  </td>
                  <td className="td text-slate-400">{customer.phone ?? '—'}</td>
                  <td className="td text-slate-400">{customer.loyaltyLevel}</td>
                  <td
                    className={`td font-mono ${customer.balanceMinor <= 0 ? 'text-rose-300' : 'text-emerald-300'}`}
                  >
                    {formatMoney(customer.balanceMinor)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      <CreateCustomerDialog
        clubId={clubId}
        open={dialogOpen}
        onClose={() => setDialogOpen(false)}
        onCreated={customers.reload}
      />
    </>
  )
}

function CreateCustomerDialog({
  clubId,
  open,
  onClose,
  onCreated,
}: {
  clubId: number
  open: boolean
  onClose: () => void
  onCreated: () => void
}) {
  const [login, setLogin] = useState('')
  const [phone, setPhone] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit() {
    setBusy(true)
    setError(null)
    try {
      await api.customers.create(clubId, login, phone || null, password)
      onCreated()
      onClose()
      setLogin('')
      setPhone('')
      setPassword('')
    } catch (e) {
      const apiError = e instanceof ApiError ? e : null
      setError(
        apiError?.status === 409
          ? 'Такой логин уже занят'
          : (apiError?.message ?? 'Не удалось создать клиента'),
      )
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal open={open} onClose={onClose} title="Новый клиент">
      <div className="space-y-3">
        <div>
          <label className="label" htmlFor="new-login">
            Логин
          </label>
          <input id="new-login" className="input" value={login} onChange={(e) => setLogin(e.target.value)} />
        </div>
        <div>
          <label className="label" htmlFor="new-phone">
            Телефон
          </label>
          <input id="new-phone" className="input" value={phone} onChange={(e) => setPhone(e.target.value)} />
        </div>
        <div>
          <label className="label" htmlFor="new-password">
            Пароль (минимум 6 символов)
          </label>
          <input
            id="new-password"
            type="password"
            className="input"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </div>

        {error && <ErrorBanner message={error} />}

        <div className="flex justify-end gap-2 pt-1">
          <button type="button" className="btn-ghost" onClick={onClose}>
            Отмена
          </button>
          <button
            type="button"
            className="btn-primary"
            disabled={busy || login.length === 0 || password.length < 6}
            onClick={submit}
          >
            Создать
          </button>
        </div>
      </div>
    </Modal>
  )
}
