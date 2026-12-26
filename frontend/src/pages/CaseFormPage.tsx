import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router'
import { caseTypesApi, casesApi, clientsApi } from '../api/endpoints'
import { CASE_STATUSES, type CaseStatus } from '../api/types'
import { ErrorBanner, Spinner } from '../components/Feedback'
import { Field } from '../components/Field'
import { useAsync, useMutation } from '../hooks/useAsync'
import { caseStatusLabel } from '../utils/format'

interface FormState {
  clientId: string
  caseTypeId: string
  title: string
  description: string
  status: CaseStatus
  assignedToId: string
  dueDate: string
  version?: number
}

/** "New case" (/cases/new, optionally ?clientId=) and "Edit case" (/cases/:id/edit). */
export function CaseFormPage() {
  const { id } = useParams()
  const caseId = id ? Number(id) : null
  const [params] = useSearchParams()
  const navigate = useNavigate()

  const existing = useAsync(() => (caseId ? casesApi.get(caseId) : Promise.resolve(null)), [caseId])
  const types = useAsync(() => caseTypesApi.list(), [])
  const assignees = useAsync(() => casesApi.assignees(), [])
  // Only active (not archived) clients can get new cases.
  const clients = useAsync(
    () => (caseId ? Promise.resolve(null) : clientsApi.search({ size: 100, sort: 'name', direction: 'asc' })),
    [caseId],
  )

  const [form, setForm] = useState<FormState>({
    clientId: params.get('clientId') ?? '',
    caseTypeId: '',
    title: '',
    description: '',
    status: 'OPEN',
    assignedToId: '',
    dueDate: '',
  })

  useEffect(() => {
    const k = existing.data
    if (k) {
      setForm({
        clientId: String(k.client.id),
        caseTypeId: String(k.caseType.id),
        title: k.title,
        description: k.description ?? '',
        status: k.status,
        assignedToId: k.assignedTo ? String(k.assignedTo.id) : '',
        dueDate: k.dueDate ?? '',
        version: k.version,
      })
    }
  }, [existing.data])

  const save = useMutation(async (f: FormState) => {
    const common = {
      caseTypeId: Number(f.caseTypeId),
      title: f.title,
      description: f.description,
      status: f.status,
      assignedToId: f.assignedToId ? Number(f.assignedToId) : null,
      dueDate: f.dueDate || null,
    }
    return caseId
      ? casesApi.update(caseId, { ...common, version: f.version ?? 0 })
      : casesApi.create({ ...common, clientId: Number(f.clientId) })
  })
  const errors = save.error?.fieldMap ?? {}

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    const saved = await save.run(form)
    if (saved) navigate(`/cases/${saved.id}`, { replace: true })
  }

  if (caseId && existing.loading) return <Spinner />
  if (caseId && existing.error) return <ErrorBanner error={existing.error} onRetry={existing.reload} />

  const typeOptions = (types.data ?? []).filter((t) => t.active || String(t.id) === form.caseTypeId)
  const back = caseId ? `/cases/${caseId}` : form.clientId && params.get('clientId') ? `/clients/${form.clientId}` : '/cases'

  return (
    <section className="narrow">
      <p>
        <Link to={back}>← Back</Link>
      </p>
      <h1>{caseId ? `Edit case ${existing.data?.reference ?? ''}` : 'New case'}</h1>
      <form className="card" onSubmit={submit} noValidate>
        <ErrorBanner error={save.error} />
        {save.error?.status === 409 && caseId && (
          <p className="muted small">
            If someone else saved this case while you were editing, <a href={`/cases/${caseId}/edit`}>reload the latest version</a>.
          </p>
        )}
        <p className="muted small">The case id (for example CASE-2026-0001) is created automatically when you save.</p>

        <Field label="Client *" htmlFor="client" error={errors.clientId}>
          {caseId ? (
            <input id="client" value={existing.data?.client.name ?? ''} disabled />
          ) : (
            <select id="client" required value={form.clientId} onChange={(e) => setForm({ ...form, clientId: e.target.value })}>
              <option value="">Choose a client…</option>
              {(clients.data?.items ?? []).map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                  {c.company ? ` (${c.company})` : ''}
                </option>
              ))}
            </select>
          )}
        </Field>

        <div className="grid-2">
          <Field label="Case type *" htmlFor="type" error={errors.caseTypeId}>
            <select id="type" required value={form.caseTypeId} onChange={(e) => setForm({ ...form, caseTypeId: e.target.value })}>
              <option value="">Choose a type…</option>
              {typeOptions.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.name}
                  {t.active ? '' : ' (inactive)'}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Stage *" htmlFor="status" error={errors.status}>
            <select
              id="status"
              value={form.status}
              onChange={(e) => {
                const s = CASE_STATUSES.find((x) => x === e.target.value)
                if (s) setForm({ ...form, status: s })
              }}
            >
              {CASE_STATUSES.map((s) => (
                <option key={s} value={s}>
                  {caseStatusLabel(s)}
                </option>
              ))}
            </select>
          </Field>
        </div>
        {types.data && types.data.length === 0 && (
          <p className="muted small">No case types yet. An Admin can add them on the Case types page.</p>
        )}

        <Field label="Title *" htmlFor="title" error={errors.title}>
          <input id="title" required maxLength={200} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
        </Field>
        <Field label="Description" htmlFor="description" error={errors.description} hint="Visible to the client in the portal.">
          <textarea
            id="description"
            rows={4}
            maxLength={10000}
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
        </Field>
        <div className="grid-2">
          <Field label="Assigned to" htmlFor="assignee" error={errors.assignedToId}>
            <select id="assignee" value={form.assignedToId} onChange={(e) => setForm({ ...form, assignedToId: e.target.value })}>
              <option value="">Nobody yet</option>
              {(assignees.data ?? []).map((u) => (
                <option key={u.id} value={u.id}>
                  {u.fullName}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Due date" htmlFor="due" error={errors.dueDate}>
            <input id="due" type="date" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} />
          </Field>
        </div>
        <div className="form-actions">
          <button type="submit" className="btn btn-primary" disabled={save.pending}>
            {save.pending ? 'Saving…' : caseId ? 'Save changes' : 'Create case'}
          </button>
          <Link to={back} className="btn">
            Cancel
          </Link>
        </div>
      </form>
    </section>
  )
}
