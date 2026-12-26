import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { clientsApi } from '../api/endpoints'
import { CLIENT_STATUSES, type ClientInput } from '../api/types'
import { ErrorBanner, Spinner } from '../components/Feedback'
import { Field } from '../components/Field'
import { Icon } from '../components/Icon'
import { useToast } from '../components/Toast'
import { TagInput } from '../components/TagInput'
import { useAsync, useMutation } from '../hooks/useAsync'
import { statusLabel } from '../utils/format'

type TextKey = 'name' | 'company' | 'email' | 'phone' | 'address' | 'notes'

/** The same rules the server checks, run in the browser so mistakes show up as you type. */
function validate(form: ClientInput): Partial<Record<TextKey, string>> {
  const e: Partial<Record<TextKey, string>> = {}
  if (!form.name.trim()) e.name = 'Name is required.'
  if (form.email.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) e.email = 'Enter a valid email, e.g. name@example.com.'
  if (!/^[0-9+()\-. ]*$/.test(form.phone)) e.phone = 'Use only digits, spaces and + ( ) - .'
  return e
}

const EMPTY: ClientInput = { name: '', company: '', email: '', phone: '', address: '', notes: '', tags: [], status: 'ACTIVE' }

/** Used for both "Add client" (/clients/new) and "Edit client" (/clients/:id/edit). */
export function ClientFormPage() {
  const { id } = useParams()
  const clientId = id ? Number(id) : null
  const navigate = useNavigate()
  const toast = useToast()
  const tagOptions = useAsync(() => clientsApi.tags(), [])
  const [touched, setTouched] = useState<Partial<Record<TextKey, boolean>>>({})
  const [submitted, setSubmitted] = useState(false)
  const existing = useAsync(() => (clientId ? clientsApi.get(clientId) : Promise.resolve(null)), [clientId])
  const [form, setForm] = useState<ClientInput>(EMPTY)

  useEffect(() => {
    const c = existing.data
    if (c) {
      setForm({
        name: c.name,
        company: c.company ?? '',
        email: c.email ?? '',
        phone: c.phone ?? '',
        address: c.address ?? '',
        notes: c.notes ?? '',
        tags: c.tags,
        status: c.status,
        version: c.version,
      })
    }
  }, [existing.data])

  const save = useMutation((body: ClientInput) => (clientId ? clientsApi.update(clientId, body) : clientsApi.create(body)))
  const clientErrors = useMemo(() => validate(form), [form])
  const serverErrors = save.error?.fieldMap ?? {}
  // A field shows its browser-side error once it has been left (blurred) or the form was submitted.
  const errors: Record<string, string | undefined> = { ...serverErrors }
  ;(Object.keys(clientErrors) as TextKey[]).forEach((k) => {
    if (touched[k] || submitted) errors[k] = clientErrors[k]
  })
  const set = (key: TextKey) => (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => setForm({ ...form, [key]: e.target.value })
  const blur = (key: TextKey) => () => setTouched((t) => ({ ...t, [key]: true }))

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setSubmitted(true)
    const firstBad = (Object.keys(clientErrors) as TextKey[])[0]
    if (firstBad) {
      document.getElementById(firstBad)?.focus()
      return
    }
    const saved = await save.run(form)
    if (saved) {
      toast.success(clientId ? `Changes to ${saved.name} saved.` : `${saved.name} was added.`)
      navigate(`/clients/${saved.id}`, { replace: true })
    }
  }

  if (clientId && existing.loading) return <Spinner />
  if (clientId && existing.error) return <ErrorBanner error={existing.error} onRetry={existing.reload} />

  return (
    <section className="narrow">
      <p>
        <Link to={clientId ? `/clients/${clientId}` : '/clients'} className="back-link">
          <Icon name="chevronLeft" size={16} /> Back
        </Link>
      </p>
      <h1>{clientId ? 'Edit client' : 'Add client'}</h1>
      <form className="card" onSubmit={submit} noValidate>
        <ErrorBanner error={save.error} />
        {save.error?.status === 409 && (
          <p className="muted small">
            Someone else saved this client while you were editing. <a href={`/clients/${clientId}/edit`}>Reload the latest version</a>.
          </p>
        )}
        <div className="grid-2">
          <Field label="Full name *" htmlFor="name" error={errors.name}>
            <input id="name" required maxLength={150} value={form.name} onChange={set('name')} onBlur={blur('name')} autoFocus={!clientId} />
          </Field>
          <Field label="Company" htmlFor="company" error={errors.company}>
            <input id="company" maxLength={150} value={form.company} onChange={set('company')} />
          </Field>
          <Field label="Email" htmlFor="email" error={errors.email}>
            <input id="email" type="email" maxLength={254} value={form.email} onChange={set('email')} onBlur={blur('email')} />
          </Field>
          <Field label="Phone" htmlFor="phone" error={errors.phone}>
            <input id="phone" type="tel" maxLength={40} value={form.phone} onChange={set('phone')} onBlur={blur('phone')} />
          </Field>
        </div>
        <Field label="Address" htmlFor="address" error={errors.address}>
          <input id="address" maxLength={500} value={form.address} onChange={set('address')} />
        </Field>
        <div className="grid-2">
          <Field label="Status *" htmlFor="status" error={errors.status}>
            <select
              id="status"
              value={form.status}
              onChange={(e) => {
                const s = CLIENT_STATUSES.find((x) => x === e.target.value)
                if (s) setForm({ ...form, status: s })
              }}
            >
              {CLIENT_STATUSES.map((s) => (
                <option key={s} value={s}>
                  {statusLabel(s)}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Tags" htmlFor="tags" error={errors.tags} hint="Press Enter after each tag.">
            <TagInput id="tags" value={form.tags} suggestions={tagOptions.data ?? []} onChange={(tags) => setForm({ ...form, tags })} />
          </Field>
        </div>
        <Field label="Notes" htmlFor="notes" error={errors.notes} hint="General information. Use the dated notes on the client page for history.">
          <textarea id="notes" rows={4} maxLength={10000} value={form.notes} onChange={set('notes')} />
          <span className={`counter${form.notes.length > 9500 ? ' counter-warn' : ''}`}>{form.notes.length.toLocaleString()} / 10,000</span>
        </Field>
        <div className="form-actions">
          <button type="submit" className="btn btn-primary" disabled={save.pending}>
            {save.pending && <span className="btn-spinner" aria-hidden="true" />}
            {save.pending ? 'Saving…' : clientId ? 'Save changes' : 'Create client'}
          </button>
          <Link to={clientId ? `/clients/${clientId}` : '/clients'} className="btn">
            Cancel
          </Link>
        </div>
      </form>
    </section>
  )
}
