import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from './AuthContext'
import { Spinner } from '../components/Feedback'

/** Only signed-in users. Others go to /login and come back afterwards. */
export function RequireAuth() {
  const { user } = useAuth()
  const location = useLocation()
  if (user === undefined) return <Spinner label="Checking your session…" />
  if (user === null) {
    const next = encodeURIComponent(location.pathname + location.search)
    return <Navigate to={`/login?next=${next}`} replace />
  }
  return <Outlet />
}

/**
 * Hides admin pages from members. This is only for a clean UI:
 * the backend rejects admin requests from members regardless.
 */
export function RequireAdmin() {
  const { user } = useAuth()
  if (!user) return null
  if (user.role !== 'ADMIN') return <Navigate to="/clients" replace />
  return <Outlet />
}

/** Login/registration pages: signed-in users skip straight to the app. */
export function GuestOnly() {
  const { user } = useAuth()
  if (user === undefined) return <Spinner label="Loading…" />
  if (user) return <Navigate to="/dashboard" replace />
  return <Outlet />
}
