import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { api } from '@/api/endpoints'
import {
  clearCredentials,
  loadCredentials,
  saveCredentials,
  UNAUTHORIZED_EVENT,
  type Credentials,
} from '@/api/client'

interface AuthState {
  credentials: Credentials | null
  isAdmin: boolean
  isCustomer: boolean
  displayName: string
  loginAsAdmin: (username: string, password: string, clubId: number) => Promise<void>
  loginAsCustomer: (login: string, password: string) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [credentials, setCredentials] = useState<Credentials | null>(() => loadCredentials())

  // Любой запрос, получивший 401, роняет вход — возвращаемся на форму логина.
  useEffect(() => {
    const onUnauthorized = () => setCredentials(null)
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
  }, [])

  const loginAsAdmin = useCallback(async (username: string, password: string, clubId: number) => {
    const candidate: Credentials = { kind: 'admin', username, password }
    // Basic не выдаёт токен, поэтому проверяем пару единственным способом —
    // защищённым запросом. Иначе неверный пароль всплыл бы на первом же экране.
    await api.auth.verifyAdmin(clubId, candidate)
    saveCredentials(candidate)
    setCredentials(candidate)
  }, [])

  const loginAsCustomer = useCallback(async (login: string, password: string) => {
    const token = await api.auth.login(login, password)
    const candidate: Credentials = {
      kind: 'customer',
      token: token.token,
      customerId: token.customerId,
      login: token.login,
      expiresAt: token.expiresAt,
    }
    saveCredentials(candidate)
    setCredentials(candidate)
  }, [])

  const logout = useCallback(() => {
    clearCredentials()
    setCredentials(null)
  }, [])

  const value = useMemo<AuthState>(
    () => ({
      credentials,
      isAdmin: credentials?.kind === 'admin',
      isCustomer: credentials?.kind === 'customer',
      displayName:
        credentials === null
          ? ''
          : credentials.kind === 'admin'
            ? credentials.username
            : credentials.login,
      loginAsAdmin,
      loginAsCustomer,
      logout,
    }),
    [credentials, loginAsAdmin, loginAsCustomer, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside <AuthProvider>')
  return context
}
