import { Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from '@/auth/AuthContext'
import { Layout } from '@/components/Layout'
import { BookingsPage } from '@/pages/BookingsPage'
import { CustomerPage } from '@/pages/CustomerPage'
import { CustomersPage } from '@/pages/CustomersPage'
import { FloorPage } from '@/pages/FloorPage'
import { LoginPage } from '@/pages/LoginPage'
import { MePage } from '@/pages/MePage'
import { ReportsPage } from '@/pages/ReportsPage'
import { SessionsPage } from '@/pages/SessionsPage'
import { TariffsPage } from '@/pages/TariffsPage'

export function App() {
  const { credentials, isAdmin } = useAuth()

  if (!credentials) return <LoginPage />

  return (
    <Routes>
      <Route element={<Layout />}>
        {isAdmin ? (
          <>
            <Route path="/floor" element={<FloorPage />} />
            <Route path="/sessions" element={<SessionsPage />} />
            <Route path="/customers" element={<CustomersPage />} />
            <Route path="/customers/:customerId" element={<CustomerPage />} />
            <Route path="/bookings" element={<BookingsPage />} />
            <Route path="/tariffs" element={<TariffsPage />} />
            <Route path="/reports" element={<ReportsPage />} />
            <Route path="*" element={<Navigate to="/floor" replace />} />
          </>
        ) : (
          <>
            {/* Клиенту доступен только свой кабинет — остальное закрыто и на бэкенде. */}
            <Route path="/me" element={<MePage />} />
            <Route path="*" element={<Navigate to="/me" replace />} />
          </>
        )}
      </Route>
    </Routes>
  )
}
