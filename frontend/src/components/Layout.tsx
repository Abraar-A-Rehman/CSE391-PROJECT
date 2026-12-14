import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router'
import { useAuth, useCurrentUser } from '../auth/AuthContext'

export function Layout() {
  const user = useCurrentUser()
  const { logout } = useAuth()
  const navigate = useNavigate()
  const [menuOpen, setMenuOpen] = useState(false)
  const close = () => setMenuOpen(false)

  return (
    <div className="app">
      <header className="topbar">
        <div className="topbar-inner">
          <NavLink to="/clients" className="brand" onClick={close}>
            Client Manager <span className="brand-firm">{user.firm.name}</span>
          </NavLink>
          <button
            type="button"
            className="menu-toggle"
            aria-expanded={menuOpen}
            aria-controls="main-nav"
            onClick={() => setMenuOpen((o) => !o)}
          >
            Menu
          </button>
          <nav id="main-nav" className={`nav${menuOpen ? ' nav-open' : ''}`}>
            <NavLink to="/clients" onClick={close}>
              Clients
            </NavLink>
            <NavLink to="/cases" onClick={close}>
              Cases
            </NavLink>
            {user.role === 'ADMIN' && (
              <>
                <NavLink to="/case-types" onClick={close}>
                  Case types
                </NavLink>
                <NavLink to="/team" onClick={close}>
                  Team
                </NavLink>
                <NavLink to="/audit" onClick={close}>
                  Audit log
                </NavLink>
              </>
            )}
            <NavLink to="/account" onClick={close}>
              {user.fullName}
            </NavLink>
            <button
              type="button"
              className="btn btn-small"
              onClick={async () => {
                close()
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
