import { useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router'
import { useAuth, useCurrentUser } from '../auth/AuthContext'
import { useHotkeys } from '../hooks/useHotkeys'
import { useTheme } from '../theme/ThemeContext'
import { Avatar } from './Avatar'
import { Icon } from './Icon'
import { ShortcutsDialog } from './ShortcutsDialog'
import { ThemeToggle } from './ThemeToggle'

export function Layout() {
  const user = useCurrentUser()
  const { logout } = useAuth()
  const { toggle: toggleTheme } = useTheme()
  const navigate = useNavigate()
  const location = useLocation()
  const [menuOpen, setMenuOpen] = useState(false)
  const [showShortcuts, setShowShortcuts] = useState(false)
  const close = () => setMenuOpen(false)

  useHotkeys({
    '/': () => {
      const box = document.getElementById('client-search')
      if (box) box.focus()
      else navigate('/clients', { state: { focusSearch: true } })
    },
    n: () => navigate('/clients/new'),
    'g d': () => navigate('/dashboard'),
    'g c': () => navigate('/clients'),
    'g s': () => navigate('/cases'),
    t: toggleTheme,
    '?': () => setShowShortcuts(true),
  })

  return (
    <div className="app">
      <header className="topbar">
        <div className="topbar-inner">
          <NavLink to="/dashboard" className="brand" onClick={close}>
            <span className="brand-logo" aria-hidden="true">
              CM
            </span>
            Client Manager <span className="brand-firm">{user.firm.name}</span>
          </NavLink>
          <ThemeToggle className="icon-btn menu-toggle" />
          <button
            type="button"
            className="icon-btn menu-toggle"
            aria-expanded={menuOpen}
            aria-controls="main-nav"
            aria-label="Menu"
            onClick={() => setMenuOpen((o) => !o)}
          >
            <Icon name={menuOpen ? 'close' : 'menu'} />
          </button>
          <nav id="main-nav" className={`nav${menuOpen ? ' nav-open' : ''}`}>
            <NavLink to="/dashboard" onClick={close}>
              <Icon name="dashboard" size={16} />
              Dashboard
            </NavLink>
            <NavLink to="/clients" onClick={close}>
              <Icon name="users" size={16} />
              Clients
            </NavLink>
            <NavLink to="/cases" onClick={close}>
              <Icon name="cases" size={16} />
              Cases
            </NavLink>
            {user.role === 'ADMIN' && (
              <>
                <NavLink to="/case-types" onClick={close}>
                  <Icon name="tag" size={16} />
                  Case types
                </NavLink>
                <NavLink to="/team" onClick={close}>
                  <Icon name="team" size={16} />
                  Team
                </NavLink>
                <NavLink to="/audit" onClick={close}>
                  <Icon name="audit" size={16} />
                  Audit log
                </NavLink>
              </>
            )}
            <span className="nav-divider" aria-hidden="true" />
            <NavLink to="/account" onClick={close} title="Your account">
              <Avatar name={user.fullName} />
              {user.fullName}
            </NavLink>
            <span className="hide-sm">
              <ThemeToggle />
            </span>
            <button
              type="button"
              className="icon-btn hide-sm"
              aria-label="Keyboard shortcuts"
              title="Keyboard shortcuts (?)"
              onClick={() => setShowShortcuts(true)}
            >
              <Icon name="keyboard" />
            </button>
            <button
              type="button"
              className="btn btn-small"
              onClick={async () => {
                close()
                await logout()
                navigate('/login', { replace: true })
              }}
            >
              <Icon name="logout" size={15} />
              Sign out
            </button>
          </nav>
        </div>
      </header>
      <main className="container">
        {/* The key makes each page fade in when the route changes. */}
        <div key={location.pathname} className="page-enter">
          <Outlet />
        </div>
      </main>
      {showShortcuts && <ShortcutsDialog onClose={() => setShowShortcuts(false)} />}
    </div>
  )
}
