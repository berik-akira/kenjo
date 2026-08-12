import { useState } from 'react'
import { ApiError } from '@/api/client'
import { api, type CreateTariffPayload } from '@/api/endpoints'
import type { TariffType, Zone } from '@/api/types'
import { useApi } from '@/hooks/useApi'
import { getClubId } from '@/lib/club'
import { formatMinutes, formatMoney, tengeToMinor } from '@/lib/format'
import { ZONE_LABELS, ZONE_ORDER } from '@/components/status'
import { Chip, EmptyState, ErrorBanner, Modal, PageHeader, Spinner } from '@/components/ui'

export function TariffsPage() {
  const clubId = getClubId()
  const tariffs = useApi(() => api.tariffs.list(clubId), [clubId])
  const [dialogOpen, setDialogOpen] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function deactivate(id: number) {
    setError(null)
    try {
      await api.tariffs.deactivate(id)
      tariffs.reload()
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Не удалось отключить тариф')
    }
  }

  return (
    <>
      <PageHeader
        title="Тарифы"
        subtitle="Почасовые и пакетные, по зонам"
        actions={
          <button type="button" className="btn-primary" onClick={() => setDialogOpen(true)}>
            Новый тариф
          </button>
        }
      />

      {error && (
        <div className="mb-4">
          <ErrorBanner message={error} />
        </div>
      )}

      <div className="card overflow-hidden">
        {tariffs.loading ? (
          <Spinner />
        ) : (tariffs.data ?? []).length === 0 ? (
          <EmptyState title="Тарифов ещё нет" hint="Без тарифа сессию не начать" />
        ) : (
          <table className="w-full">
            <thead className="border-b border-ink-600 bg-ink-700/40">
              <tr>
                <th className="th">Название</th>
                <th className="th">Зона</th>
                <th className="th">Тип</th>
                <th className="th">Цена</th>
                <th className="th">Действует</th>
                <th className="th" />
              </tr>
            </thead>
            <tbody className="divide-y divide-ink-700">
              {(tariffs.data ?? []).map((tariff) => (
                <tr key={tariff.id} className="hover:bg-ink-700/30">
                  <td className="td font-medium text-white">{tariff.name}</td>
                  <td className="td text-slate-400">{ZONE_LABELS[tariff.zone]}</td>
                  <td className="td">
                    <Chip className="border-ink-500 text-slate-300">
                      {tariff.type === 'HOURLY' ? 'Почасовой' : 'Пакет'}
                    </Chip>
                  </td>
                  <td className="td font-mono">
                    {tariff.type === 'HOURLY'
                      ? `${formatMoney(tariff.priceMinorPerHour ?? 0)}/час`
                      : `${formatMoney(tariff.packagePriceMinor ?? 0)} / ${formatMinutes(tariff.packageMinutes ?? 0)}`}
                  </td>
                  <td className="td text-slate-400">
                    {tariff.activeFrom && tariff.activeTo
                      ? `${tariff.activeFrom.slice(0, 5)}–${tariff.activeTo.slice(0, 5)}`
                      : 'круглосуточно'}
                  </td>
                  <td className="td text-right">
                    <button
                      type="button"
                      className="btn-danger !py-1"
                      onClick={() => deactivate(tariff.id)}
                    >
                      Отключить
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>

      <CreateTariffDialog
        clubId={clubId}
        open={dialogOpen}
        onClose={() => setDialogOpen(false)}
        onCreated={tariffs.reload}
      />
    </>
  )
}

function CreateTariffDialog({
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
  const [name, setName] = useState('')
  const [type, setType] = useState<TariffType>('HOURLY')
  const [zone, setZone] = useState<Zone>('STANDARD')
  const [pricePerHour, setPricePerHour] = useState('')
  const [packageMinutes, setPackageMinutes] = useState('')
  const [packagePrice, setPackagePrice] = useState('')
  const [activeFrom, setActiveFrom] = useState('')
  const [activeTo, setActiveTo] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit() {
    setBusy(true)
    setError(null)
    try {
      const payload: CreateTariffPayload = {
        name,
        type,
        zone,
        priceMinorPerHour: type === 'HOURLY' ? tengeToMinor(Number(pricePerHour)) : null,
        packageMinutes: type === 'PACKAGE' ? Number(packageMinutes) : null,
        packagePriceMinor: type === 'PACKAGE' ? tengeToMinor(Number(packagePrice)) : null,
        // Бэкенд требует, чтобы границы задавались вместе либо не задавались вовсе.
        activeFrom: activeFrom ? `${activeFrom}:00` : null,
        activeTo: activeTo ? `${activeTo}:00` : null,
      }
      await api.tariffs.create(clubId, payload)
      onCreated()
      onClose()
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Не удалось создать тариф')
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal open={open} onClose={onClose} title="Новый тариф">
      <div className="space-y-3">
        <div>
          <label className="label" htmlFor="t-name">
            Название
          </label>
          <input id="t-name" className="input" value={name} onChange={(e) => setName(e.target.value)} />
        </div>

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label" htmlFor="t-type">
              Тип
            </label>
            <select
              id="t-type"
              className="input"
              value={type}
              onChange={(e) => setType(e.target.value as TariffType)}
            >
              <option value="HOURLY">Почасовой</option>
              <option value="PACKAGE">Пакет</option>
            </select>
          </div>
          <div>
            <label className="label" htmlFor="t-zone">
              Зона
            </label>
            <select
              id="t-zone"
              className="input"
              value={zone}
              onChange={(e) => setZone(e.target.value as Zone)}
            >
              {ZONE_ORDER.map((z) => (
                <option key={z} value={z}>
                  {ZONE_LABELS[z]}
                </option>
              ))}
            </select>
          </div>
        </div>

        {type === 'HOURLY' ? (
          <div>
            <label className="label" htmlFor="t-price">
              Цена часа, ₸
            </label>
            <input
              id="t-price"
              className="input"
              inputMode="decimal"
              value={pricePerHour}
              onChange={(e) => setPricePerHour(e.target.value)}
            />
          </div>
        ) : (
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="label" htmlFor="t-minutes">
                Минут в пакете
              </label>
              <input
                id="t-minutes"
                className="input"
                inputMode="numeric"
                value={packageMinutes}
                onChange={(e) => setPackageMinutes(e.target.value)}
              />
            </div>
            <div>
              <label className="label" htmlFor="t-pkg-price">
                Цена пакета, ₸
              </label>
              <input
                id="t-pkg-price"
                className="input"
                inputMode="decimal"
                value={packagePrice}
                onChange={(e) => setPackagePrice(e.target.value)}
              />
            </div>
          </div>
        )}

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label" htmlFor="t-from">
              Действует с
            </label>
            <input
              id="t-from"
              type="time"
              className="input"
              value={activeFrom}
              onChange={(e) => setActiveFrom(e.target.value)}
            />
          </div>
          <div>
            <label className="label" htmlFor="t-to">
              по
            </label>
            <input
              id="t-to"
              type="time"
              className="input"
              value={activeTo}
              onChange={(e) => setActiveTo(e.target.value)}
            />
          </div>
        </div>
        <p className="text-xs text-slate-500">
          Оставьте оба поля пустыми для круглосуточного тарифа. Ночной задаётся как 22:00–08:00.
        </p>

        {error && <ErrorBanner message={error} />}

        <div className="flex justify-end gap-2 pt-1">
          <button type="button" className="btn-ghost" onClick={onClose}>
            Отмена
          </button>
          <button type="button" className="btn-primary" disabled={busy || !name} onClick={submit}>
            Создать
          </button>
        </div>
      </div>
    </Modal>
  )
}
