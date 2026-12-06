import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { authApi } from '../api/endpoints'
import { onUnauthorized } from '../api/http'
import type { Me } from '../api/types'

interface AuthState {
  /** undefined = still checking the session; null = signed out. */
  user: Me | null | undefined
  sessionExpired: boolean
  setUser: (user: Me | null) => void
  logout: () => Promise<void>
}

const AuthContext = createContext<AuthState | null>(null)

/**
 * The backend session (HttpOnly cookie) is the source of truth. On start-up we ask
 * /api/auth/me who is signed in; nothing about the user is kept in localStorage.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUserState] = useState<Me | null | undefined>(undefined)
  const [sessionExpired, setSessionExpired] = useState(false)

  useEffect(() => {
    authApi
      .me()
      .then(setUserState)
      .catch(() => setUserState(null))
  }, [])

  useEffect(
    () =>
      onUnauthorized(() => {
        setUserState((current) => {
          if (current) setSessionExpired(true)
          return null
        })
      }),
    [],
  )

  const setUser = useCallback((u: Me | null) => {
    setSessionExpired(false)
    setUserState(u)
  }, [])

  const logout = useCallback(async () => {
    try {
      await authApi.logout()
    } finally {
      setSessionExpired(false)
      setUserState(null)
    }
  }, [])

  const value = useMemo(() => ({ user, sessionExpired, setUser, logout }), [user, sessionExpired, setUser, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}

/** For pages that are only rendered for signed-in users. */
export function useCurrentUser(): Me {
  const { user } = useAuth()
  if (!user) throw new Error('useCurrentUser used outside a protected route')
  return user
}
