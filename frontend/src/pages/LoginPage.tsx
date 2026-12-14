import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { authApi } from '../api/endpoints'
import { useAuth } from '../auth/AuthContext'
import { AuthBrand } from '../components/AuthBrand'
import { ErrorBanner } from '../components/Feedback'
import { PasswordInput } from '../components/PasswordInput'
import { Field } from '../components/Field'
import { useMutation } from '../hooks/useAsync'

/** Only allow redirects to paths inside this app (prevents open-redirects via ?next=). */
function safeNext(next: string | null): string {
  return next && next.startsWith('/') && !next.startsWith('//') ? next : '/dashboard'
}

export function LoginPage() {
  const { setUser, sessionExpired } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const login = useMutation(authApi.login)

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    const me = await login.run(email, password)
    if (me) {
      setUser(me)
      navigate(safeNext(params.get('next')), { replace: true })
    }
  }

  return (
    <div className="auth-page">
      <form className="card auth-card" onSubmit={submit} noValidate>
        <AuthBrand />
        <h1>Welcome back</h1>
        <p className="muted">Sign in to manage your firm's clients.</p>
        {sessionExpired && <div className="alert alert-info">Your session has expired. Please sign in again.</div>}
        <ErrorBanner error={login.error} />
        <Field label="Email" htmlFor="email">
          <input id="email" type="email" autoComplete="username" required value={email} onChange={(e) => setEmail(e.target.value)} />
        </Field>
        <Field label="Password" htmlFor="password">
          <PasswordInput
            id="password"
            autoComplete="current-password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </Field>
        <button type="submit" className="btn btn-primary btn-block" disabled={login.pending}>
          {login.pending ? 'Signing in…' : 'Sign in'}
        </button>
        <p className="muted center">
          New firm? <Link to="/register">Create a firm account</Link>
        </p>
      </form>
    </div>
  )
}
