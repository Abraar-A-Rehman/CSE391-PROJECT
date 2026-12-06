import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { clientsApi } from '../api/endpoints'
import { CLIENT_STATUSES, type ClientInput } from '../api/types'
import { ErrorBanner, Spinner } from '../components/Feedback'
import { Field } from '../components/Field'
import { TagInput } from '../components/TagInput'
import { useAsync, useMutation } from '../hooks/useAsync'
import { statusLabel } from '../utils/format'

const EMPTY: ClientInput = { name: '', company: '', email: '', phone: '', address: '', notes: '', tags: [], status: 'ACTIVE' }

/** Used for both "Add client" (/clients/new) and "Edit client" (/clients/:id/edit). */
export function ClientFormPage() {
  const { id } = useParams()
  const clientId = id ? Number(id) : null
  const navigate = useNavigate()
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
  const errors = save.error?.fieldMap ?? {}
  const set = (key: 'name' | 'company' | 'email' | 'phone' | 'address' | 'notes') =>
    (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => setForm({ ...form, [key]: e.target.value })

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    const saved = await save.run(form)
    if (saved) navigate(`/clients/${saved.id}`, { replace: true })
  }

  if (clientId && existing.loading) return <Spinner />
  if (clientId && existing.error) return <ErrorBanner error={existing.error} onRetry={existing.reload} />

  return (
    <section className="narrow">
      <p>
        <Link to={clientId ? `/clients/${clientId}` : '/clients'}>← Back</Link>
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
            <input id="name" required maxLength={150} value={form.name} onChange={set('name')} />
          </Field>
          <Field label="Company" htmlFor="company" error={errors.company}>
            <input id="company" maxLength={150} value={form.company} onChange={set('company')} />
          </Field>
          <Field label="Email" htmlFor="email" error={errors.email}>
            <input id="email" type="email" maxLength={254} value={form.email} onChange={set('email')} />
          </Field>
          <Field label="Phone" htmlFor="phone" error={errors.phone}>
            <input id="phone" type="tel" maxLength={40} value={form.phone} onChange={set('phone')} />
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
            <TagInput id="tags" value={form.tags} onChange={(tags) => setForm({ ...form, tags })} />
          </Field>
        </div>
        <Field label="Notes" htmlFor="notes" error={errors.notes} hint="General information. Use the dated notes on the client page for history.">
          <textarea id="notes" rows={4} maxLength={10000} value={form.notes} onChange={set('notes')} />
        </Field>
        <div className="form-actions">
          <button type="submit" className="btn btn-primary" disabled={save.pending}>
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
