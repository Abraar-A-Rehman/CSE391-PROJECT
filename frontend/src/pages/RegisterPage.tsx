import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { authApi } from '../api/endpoints'
import { useAuth } from '../auth/AuthContext'
import { AuthBrand } from '../components/AuthBrand'
import { ErrorBanner } from '../components/Feedback'
import { PasswordInput, PasswordRules } from '../components/PasswordInput'
import { Field } from '../components/Field'
import { useMutation } from '../hooks/useAsync'

export function RegisterPage() {
  const { setUser } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ firmName: '', fullName: '', email: '', password: '' })
  const register = useMutation(authApi.registerFirm)
  const errors = register.error?.fieldMap ?? {}
  const set = (key: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setForm({ ...form, [key]: e.target.value })

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    const me = await register.run(form)
    if (me) {
      setUser(me)
      navigate('/dashboard', { replace: true })
    }
  }

  return (
    <div className="auth-page">
      <form className="card auth-card" onSubmit={submit} noValidate>
        <AuthBrand />
        <h1>Create your firm</h1>
        <p className="muted">You will be the firm's admin and can invite your team afterwards.</p>
        <ErrorBanner error={register.error} />
        <Field label="Firm name" htmlFor="firmName" error={errors.firmName}>
          <input id="firmName" required maxLength={150} value={form.firmName} onChange={set('firmName')} />
        </Field>
        <Field label="Your full name" htmlFor="fullName" error={errors.fullName}>
          <input id="fullName" required maxLength={150} autoComplete="name" value={form.fullName} onChange={set('fullName')} />
        </Field>
        <Field label="Email" htmlFor="email" error={errors.email}>
          <input id="email" type="email" required autoComplete="email" value={form.email} onChange={set('email')} />
        </Field>
        <Field label="Password" htmlFor="password" error={errors.password}>
          <PasswordInput id="password" required autoComplete="new-password" value={form.password} onChange={set('password')} />
          {!errors.password && <PasswordRules value={form.password} />}
        </Field>
        <button type="submit" className="btn btn-primary btn-block" disabled={register.pending}>
          {register.pending ? 'Creating…' : 'Create firm'}
        </button>
        <p className="muted center">
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </form>
    </div>
  )
}
