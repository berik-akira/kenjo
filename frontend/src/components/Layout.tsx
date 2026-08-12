import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '@/auth/AuthContext'

interface NavItem {
  to: string
  label: string
  icon: string
}

const ADMIN_NAV: NavItem[] = [
  { to: '/floor', label: 'Зал', icon: '▦' },
  { to: '/sessions', label: 'Сессии', icon: '▶' },
  { to: '/customers', label: 'Клиенты', icon: '☺' },
  { to: '/bookings', label: 'Брони', icon: '◷' },
  { to: '/tariffs', label: 'Тарифы', icon: '₸' },
  { to: '/reports', label: 'Отчёты', icon: '◔' },
]

const CUSTOMER_NAV: NavItem[] = [{ to: '/me', label: 'Мой кабинет', icon: '☺' }]

export function Layout() {
  const { isAdmin, displayName, logout } = useAuth()
  const nav = isAdmin ? ADMIN_NAV : CUSTOMER_NAV

  return (
    <div className="flex h-full">
      <aside className="flex w-56 shrink-0 flex-col border-r border-ink-700 bg-ink-800">
        <div className="flex items-center gap-2 px-5 py-4">
          <span className="grid h-8 w-8 place-items-center rounded-lg bg-accent text-sm font-bold text-white">
            K
          </span>
          <span className="text-sm font-semibold tracking-wide text-white">KENJO</span>
        </div>

        <nav className="flex-1 space-y-1 px-3 py-2">
          {nav.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-lg px-3 py-2 text-sm transition ${
                  isActive
                    ? 'bg-accent/15 font-medium text-white'
                    : 'text-slate-400 hover:bg-ink-700 hover:text-slate-200'
                }`
              }
            >
              <span aria-hidden className="w-4 text-center text-xs opacity-70">
                {item.icon}
              </span>
              {item.label}
            </NavLink>
          ))}
        </nav>

        <div className="border-t border-ink-700 px-4 py-3">
          <p className="truncate text-sm text-slate-300">{displayName}</p>
          <p className="mb-2 text-xs text-slate-500">{isAdmin ? 'Администратор' : 'Клиент'}</p>
          <button type="button" className="btn-ghost w-full !py-1.5" onClick={logout}>
            Выйти
          </button>
        </div>
      </aside>

      <main className="flex-1 overflow-y-auto p-6">
        <Outlet />
      </main>
    </div>
  )
}
