import { useMemo, useState } from 'react'
import { ApiError } from '@/api/client'
import { api } from '@/api/endpoints'
import type { Workstation } from '@/api/types'
import { useApi } from '@/hooks/useApi'
import { getClubId } from '@/lib/club'
import { formatMinutes, formatMoney } from '@/lib/format'
import { ErrorBanner, Modal, Spinner } from '@/components/ui'

interface Props {
  workstation: Workstation
  open: boolean
  onClose: () => void
  onStarted: () => void
}

export function StartSessionDialog({ workstation, open, onClose, onStarted }: Props) {
  const clubId = getClubId()
  const [search, setSearch] = useState('')
  const [customerId, setCustomerId] = useState<number | null>(null)
  const [tariffId, setTariffId] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const customers = useApi(() => api.customers.list(clubId, search), [clubId, search], { skip: !open })
  const tariffs = useApi(() => api.tariffs.list(clubId), [clubId], { skip: !open })

  // Тариф обязан совпадать с зоной машины — иначе бэкенд ответит 409.
  // Отфильтровать заранее честнее, чем дать выбрать и показать ошибку.
  const applicable = useMemo(
    () => (tariffs.data ?? []).filter((t) => t.zone === workstation.zone),
    [tariffs.data, workstation.zone],
  )

  const selectedCustomer = (customers.data ?? []).find((c) => c.id === customerId) ?? null
  const selectedTariff = applicable.find((t) => t.id === tariffId) ?? null

  const packageTooExpensive =
    selectedTariff?.type === 'PACKAGE' &&
    selectedCustomer !== null &&
    (selectedTariff.packagePriceMinor ?? 0) > selectedCustomer.balanceMinor

  const noMoney = selectedTariff?.type === 'HOURLY' && (selectedCustomer?.balanceMinor ?? 0) <= 0

  async function submit() {
    if (customerId === null || tariffId === null) return
    setBusy(true)
    setError(null)
    try {
      await api.sessions.start(workstation.id, customerId, tariffId)
      onStarted()
      onClose()
    } catch (e) {
      const apiError = e instanceof ApiError ? e : null
      setError(
        apiError?.status === 402
          ? 'Недостаточно средств на балансе клиента'
          : (apiError?.message ?? 'Не удалось начать сессию'),
      )
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal open={open} onClose={onClose} title={`Начать сессию — ПК №${workstation.number}`}>
      <div className="space-y-4">
        <div>
          <label className="label" htmlFor="customer-search">
            Клиент
          </label>
          <input
            id="customer-search"
            className="input mb-2"
            placeholder="Поиск по логину"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <div className="max-h-40 overflow-y-auto rounded-lg border border-ink-600">
            {customers.loading && <Spinner label="Ищем" />}
            {!customers.loading && (customers.data ?? []).length === 0 && (
              <p className="p-3 text-xs text-slate-500">Никого не найдено</p>
            )}
            {(customers.data ?? []).map((customer) => (
              <button
                key={customer.id}
                type="button"
                onClick={() => setCustomerId(customer.id)}
                className={`flex w-full items-center justify-between px-3 py-2 text-left text-sm transition ${
                  customerId === customer.id ? 'bg-accent/20 text-white' : 'hover:bg-ink-700'
                }`}
              >
                <span>{customer.login}</span>
                <span className="font-mono text-xs text-slate-400">
                  {formatMoney(customer.balanceMinor)}
                </span>
              </button>
            ))}
          </div>
        </div>

        <div>
          <label className="label" htmlFor="tariff">
            Тариф ({workstation.zone})
          </label>
          {applicable.length === 0 ? (
            <p className="text-xs text-amber-300">
              Для этой зоны нет активных тарифов — создайте его на странице «Тарифы».
            </p>
          ) : (
            <select
              id="tariff"
              className="input"
              value={tariffId ?? ''}
              onChange={(e) => setTariffId(e.target.value ? Number(e.target.value) : null)}
            >
              <option value="">— выберите —</option>
              {applicable.map((tariff) => (
                <option key={tariff.id} value={tariff.id}>
                  {tariff.name} —{' '}
                  {tariff.type === 'HOURLY'
                    ? `${formatMoney(tariff.priceMinorPerHour ?? 0)}/час`
                    : `${formatMinutes(tariff.packageMinutes ?? 0)} за ${formatMoney(tariff.packagePriceMinor ?? 0)}`}
                </option>
              ))}
            </select>
          )}
        </div>

        {packageTooExpensive && (
          <p className="text-xs text-amber-300">
            Баланса не хватает на пакет — пакет списывается целиком при старте.
          </p>
        )}
        {noMoney && (
          <p className="text-xs text-amber-300">
            Баланс нулевой: почасовую сессию начать нельзя, сначала пополните счёт.
          </p>
        )}

        {error && <ErrorBanner message={error} />}

        <div className="flex justify-end gap-2">
          <button type="button" className="btn-ghost" onClick={onClose}>
            Отмена
          </button>
          <button
            type="button"
            className="btn-primary"
            disabled={busy || customerId === null || tariffId === null}
            onClick={submit}
          >
            {busy ? 'Запускаем…' : 'Начать'}
          </button>
        </div>
      </div>
    </Modal>
  )
}
