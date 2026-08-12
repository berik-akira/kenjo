import { useState, type FormEvent } from 'react'
import { ApiError } from '@/api/client'
import { useAuth } from '@/auth/AuthContext'
import { getClubId, setClubId } from '@/lib/club'
import { ErrorBanner } from '@/components/ui'

type Mode = 'admin' | 'customer'

export function LoginPage() {
  const { loginAsAdmin, loginAsCustomer } = useAuth()

  const [mode, setMode] = useState<Mode>('admin')
  const [login, setLogin] = useState('')
  const [password, setPassword] = useState('')
  const [club, setClub] = useState(() => String(getClubId()))
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      if (mode === 'admin') {
        const clubId = Number(club)
        if (!Number.isFinite(clubId) || clubId <= 0) throw new ApiError(0, 'bad_club', 'Неверный номер клуба')
        await loginAsAdmin(login, password, clubId)
        setClubId(clubId)
      } else {
        await loginAsCustomer(login, password)
      }
    } catch (e) {
      const apiError = e instanceof ApiError ? e : null
      setError(
        apiError?.isUnauthorized
          ? 'Неверный логин или пароль'
          : (apiError?.message ?? 'Не удалось войти'),
      )
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="grid h-full place-items-center p-4">
      <div className="w-full max-w-sm">
        <div className="mb-6 text-center">
          <span className="mx-auto mb-3 grid h-11 w-11 place-items-center rounded-xl bg-accent text-lg font-bold text-white">
            K
          </span>
          <h1 className="text-lg font-semibold text-white">Kenjo</h1>
          <p className="text-sm text-slate-400">Управление компьютерным клубом</p>
        </div>

        <div className="card p-5">
          <div className="mb-4 grid grid-cols-2 gap-1 rounded-lg bg-ink-700 p-1">
            {(['admin', 'customer'] as const).map((value) => (
              <button
                key={value}
                type="button"
                onClick={() => {
                  setMode(value)
                  setError(null)
                }}
                className={`rounded-md px-3 py-1.5 text-sm transition ${
                  mode === value ? 'bg-accent text-white' : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                {value === 'admin' ? 'Персонал' : 'Клиент'}
              </button>
            ))}
          </div>

          <form onSubmit={submit} className="space-y-3">
            {mode === 'admin' && (
              <div>
                <label className="label" htmlFor="club">
                  Клуб
                </label>
                <input
                  id="club"
                  className="input"
                  value={club}
                  onChange={(e) => setClub(e.target.value)}
                  inputMode="numeric"
                  required
                />
              </div>
            )}

            <div>
              <label className="label" htmlFor="login">
                Логин
              </label>
              <input
                id="login"
                className="input"
                value={login}
                onChange={(e) => setLogin(e.target.value)}
                autoComplete="username"
                required
              />
            </div>

            <div>
              <label className="label" htmlFor="password">
                Пароль
              </label>
              <input
                id="password"
                type="password"
                className="input"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                autoComplete="current-password"
                required
              />
            </div>

            {error && <ErrorBanner message={error} />}

            <button type="submit" className="btn-primary w-full" disabled={busy}>
              {busy ? 'Проверяем…' : 'Войти'}
            </button>
          </form>
        </div>

        <p className="mt-4 text-center text-xs text-slate-600">
          Персонал входит по учётной записи администратора, клиент — по своему логину.
        </p>
      </div>
    </div>
  )
}
