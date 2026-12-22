import { NavLink, Outlet, useNavigate } from 'react-router'
import { useAuth, useCurrentUser } from '../auth/AuthContext'
import { ThemeToggle } from './ThemeToggle'

/** Simple layout for client-portal logins: their cases and their account, nothing else. */
export function PortalLayout() {
  const user = useCurrentUser()
  const { logout } = useAuth()
  const navigate = useNavigate()

  return (
    <div className="app">
      <header className="topbar">
        <div className="topbar-inner">
          <NavLink to="/portal" className="brand">
            {user.firm.name} <span className="brand-firm">Client portal</span>
          </NavLink>
          <nav className="nav nav-open portal-nav">
            <NavLink to="/portal" end>
              My cases
            </NavLink>
            <NavLink to="/portal/account">{user.fullName}</NavLink>
            <ThemeToggle />
            <button
              type="button"
              className="btn btn-small"
              onClick={async () => {
                await logout()
                navigate('/login', { replace: true })
              }}
            >
              Sign out
            </button>
          </nav>
        </div>
      </header>
      <main className="container">
        <Outlet />
      </main>
    </div>
  )
}
