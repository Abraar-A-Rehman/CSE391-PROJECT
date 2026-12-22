import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from './AuthContext'
import { Spinner } from '../components/Feedback'
import type { Role } from '../api/types'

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

/** Where a signed-in user starts: staff see the dashboard, client-portal logins see their cases. */
export function homePath(role: Role): string {
  return role === 'CLIENT' ? '/portal' : '/dashboard'
}

/**
 * Staff pages (Admin and Member). Client-portal logins are sent to the portal.
 * Again only for a clean UI: the backend rejects CLIENT logins on every staff endpoint.
 */
export function RequireStaff() {
  const { user } = useAuth()
  if (!user) return null
  if (user.role === 'CLIENT') return <Navigate to="/portal" replace />
  return <Outlet />
}

/** Client-portal pages. Staff are sent back to the staff app. */
export function RequireClient() {
  const { user } = useAuth()
  if (!user) return null
  if (user.role !== 'CLIENT') return <Navigate to={homePath(user.role)} replace />
  return <Outlet />
}

/** Login/registration pages: signed-in users skip straight to the app. */
export function GuestOnly() {
  const { user } = useAuth()
  if (user === undefined) return <Spinner label="Loading…" />
  if (user) return <Navigate to={homePath(user.role)} replace />
  return <Outlet />
}
