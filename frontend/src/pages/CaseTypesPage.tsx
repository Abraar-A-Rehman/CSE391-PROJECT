import { useState, type FormEvent } from 'react'
import { caseTypesApi } from '../api/endpoints'
import type { CaseType } from '../api/types'
import { ConfirmButton } from '../components/ConfirmButton'
import { EmptyState, ErrorBanner, Spinner } from '../components/Feedback'
import { Field } from '../components/Field'
import { useAsync, useMutation } from '../hooks/useAsync'

/** Admin only: the firm's list of case types. Types in use can be made inactive but not deleted. */
export function CaseTypesPage() {
  const types = useAsync(() => caseTypesApi.list(), [])
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [editing, setEditing] = useState<CaseType | null>(null)

  const create = useMutation(() => caseTypesApi.create({ name, description, active: true }))
  const update = useMutation((t: CaseType) => caseTypesApi.update(t.id, { name: t.name, description: t.description ?? '', active: t.active }))
  const remove = useMutation((id: number) => caseTypesApi.remove(id))

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (await create.run()) {
      setName('')
      setDescription('')
      types.reload()
    }
  }

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Case types</h1>
          <p className="muted">The kinds of work your firm does. Staff choose one when they open a case.</p>
        </div>
      </div>

      <form className="card" onSubmit={submit}>
        <h2>Add a case type</h2>
        <ErrorBanner error={create.error?.fieldErrors.length ? null : create.error} />
        <div className="grid-2">
          <Field label="Name *" htmlFor="type-name" error={create.error?.fieldMap.name}>
            <input id="type-name" required maxLength={100} value={name} onChange={(e) => setName(e.target.value)} />
          </Field>
          <Field label="Description" htmlFor="type-desc" error={create.error?.fieldMap.description}>
            <input id="type-desc" maxLength={500} value={description} onChange={(e) => setDescription(e.target.value)} />
          </Field>
        </div>
        <button type="submit" className="btn btn-primary" disabled={create.pending || !name.trim()}>
          {create.pending ? 'Adding…' : 'Add case type'}
        </button>
      </form>

      <ErrorBanner error={types.error ?? update.error ?? remove.error} onRetry={types.error ? types.reload : undefined} />
      {types.loading && !types.data && <Spinner />}
      {types.data && types.data.length === 0 && <EmptyState title="No case types yet." />}
      {types.data && types.data.length > 0 && (
        <div className="table-wrap card">
          <table className="table">
            <thead>
              <tr>
                <th>Name</th>
                <th className="hide-sm">Description</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {types.data.map((t) =>
                editing?.id === t.id ? (
                  <tr key={t.id}>
                    <td>
                      <input aria-label="Name" maxLength={100} value={editing.name} onChange={(e) => setEditing({ ...editing, name: e.target.value })} />
                    </td>
                    <td className="hide-sm">
                      <input
                        aria-label="Description"
                        maxLength={500}
                        value={editing.description ?? ''}
                        onChange={(e) => setEditing({ ...editing, description: e.target.value })}
                      />
                    </td>
                    <td>{t.active ? 'Active' : 'Inactive'}</td>
                    <td className="actions">
                      <button
                        type="button"
                        className="btn btn-primary btn-small"
                        disabled={update.pending || !editing.name.trim()}
                        onClick={async () => {
                          if (await update.run(editing)) {
                            setEditing(null)
                            types.reload()
                          }
                        }}
                      >
                        Save
                      </button>
                      <button type="button" className="btn btn-small" onClick={() => setEditing(null)}>
                        Cancel
                      </button>
                    </td>
                  </tr>
                ) : (
                  <tr key={t.id}>
                    <td>{t.name}</td>
                    <td className="hide-sm">{t.description ?? '—'}</td>
                    <td>{t.active ? <span className="badge badge-active">Active</span> : <span className="badge badge-inactive">Inactive</span>}</td>
                    <td className="actions">
                      <button type="button" className="btn btn-small" onClick={() => setEditing(t)}>
                        Edit
                      </button>
                      <button
                        type="button"
                        className="btn btn-small"
                        disabled={update.pending}
                        onClick={async () => {
                          if (await update.run({ ...t, active: !t.active })) types.reload()
                        }}
                      >
                        {t.active ? 'Make inactive' : 'Make active'}
                      </button>
                      <ConfirmButton
                        label="Delete"
                        className="btn btn-small btn-danger"
                        confirmLabel="Delete this type?"
                        onConfirm={async () => {
                          await remove.run(t.id)
                          types.reload()
                        }}
                      />
                    </td>
                  </tr>
                ),
              )}
            </tbody>
          </table>
          <p className="muted small">A type that is used by cases cannot be deleted. Make it inactive to stop it being used for new cases.</p>
        </div>
      )}
    </section>
  )
}
