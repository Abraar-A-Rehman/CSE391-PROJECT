import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { invitationsApi } from '../api/endpoints'
import { useAuth } from '../auth/AuthContext'
import { homePath } from '../auth/guards'
import { ErrorBanner, Spinner } from '../components/Feedback'
import { Field } from '../components/Field'
import { useAsync, useMutation } from '../hooks/useAsync'
import { roleLabel } from '../utils/format'
import { AuthBrand } from '../components/AuthBrand'
import { PasswordInput, PasswordRules } from '../components/PasswordInput'

export function AcceptInvitePage() {
  const [params] = useSearchParams()
  const token = params.get('token') ?? ''
  const { setUser } = useAuth()
  const navigate = useNavigate()
  const preview = useAsync(() => invitationsApi.preview(token), [token])
  const accept = useMutation(invitationsApi.accept)
  const [fullName, setFullName] = useState('')
  const [password, setPassword] = useState('')
  const errors = accept.error?.fieldMap ?? {}

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    const me = await accept.run(token, fullName, password)
    if (me) {
      setUser(me)
      navigate(homePath(me.role), { replace: true })
    }
  }

  return (
    <div className="auth-page">
      <div className="card auth-card">
        <AuthBrand />
        <h1>{preview.data?.role === 'CLIENT' ? 'Set up your client login' : 'Join your team'}</h1>
        {preview.loading && <Spinner label="Checking invitation…" />}
        {preview.error && (
          <>
            <ErrorBanner error={preview.error} />
            <p className="muted">
              <Link to="/login">Go to sign in</Link>
            </p>
          </>
        )}
        {preview.data && (
          <form onSubmit={submit} noValidate>
            {preview.data.role === 'CLIENT' ? (
              <p>
                <strong>{preview.data.firmName}</strong> has invited you to follow the progress of your cases online.
              </p>
            ) : (
              <p>
                You have been invited to join <strong>{preview.data.firmName}</strong> as{' '}
                <strong>{roleLabel(preview.data.role)}</strong>.
              </p>
            )}
            <ErrorBanner error={accept.error} />
            <Field label="Email" htmlFor="email">
              <input id="email" value={preview.data.email} disabled />
            </Field>
            <Field label="Your full name" htmlFor="fullName" error={errors.fullName}>
              <input id="fullName" required maxLength={150} autoComplete="name" value={fullName} onChange={(e) => setFullName(e.target.value)} />
            </Field>
            <Field label="Choose a password" htmlFor="password" error={errors.password}>
              <PasswordInput id="password" required autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} />
              {!errors.password && <PasswordRules value={password} />}
            </Field>
            <button type="submit" className="btn btn-primary btn-block" disabled={accept.pending}>
              {accept.pending ? 'Joining…' : 'Accept invitation'}
            </button>
          </form>
        )}
      </div>
    </div>
  )
}
