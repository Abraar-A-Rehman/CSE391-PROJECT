import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { clientsApi } from '../api/endpoints'
import { useCurrentUser } from '../auth/AuthContext'
import { ClientCasesPanel } from '../components/cases/ClientCasesPanel'
import { ConfirmButton } from '../components/ConfirmButton'
import { EmptyState, ErrorBanner, Spinner } from '../components/Feedback'
import { StatusBadge } from '../components/StatusBadge'
import { useAsync, useMutation } from '../hooks/useAsync'
import { formatDateTime } from '../utils/format'

export function ClientDetailPage() {
  const clientId = Number(useParams().id)
  const me = useCurrentUser()
  const navigate = useNavigate()
  const client = useAsync(() => clientsApi.get(clientId), [clientId])
  const notes = useAsync(() => clientsApi.notes(clientId), [clientId])
  const [noteText, setNoteText] = useState('')

  const addNote = useMutation((body: string) => clientsApi.addNote(clientId, body))
  const removeNote = useMutation((noteId: number) => clientsApi.removeNote(clientId, noteId))
  const removeClient = useMutation(async () => {
    await clientsApi.remove(clientId)
    return true
  })

  const submitNote = async (e: FormEvent) => {
    e.preventDefault()
    const note = await addNote.run(noteText)
    if (note) {
      setNoteText('')
      notes.setData([note, ...(notes.data ?? [])])
    }
  }

  if (client.loading && !client.data) return <Spinner />
  if (client.error)
    return (
      <section>
        <p>
          <Link to="/clients">← All clients</Link>
        </p>
        <ErrorBanner error={client.error} onRetry={client.error.status === 404 ? undefined : client.reload} />
      </section>
    )
  if (!client.data) return null
  const c = client.data

  return (
    <section>
      <p>
        <Link to="/clients">← All clients</Link>
      </p>
      <div className="page-header">
        <div>
          <h1>{c.name}</h1>
          <p className="muted">{c.company ?? 'No company'}</p>
        </div>
        <div className="actions">
          {!c.archived && (
            <Link to={`/clients/${c.id}/edit`} className="btn">
              Edit
            </Link>
          )}
          <ConfirmButton
            label="Delete"
            confirmLabel="Delete permanently? (Clients with cases must be archived instead.)"
            disabled={removeClient.pending}
            onConfirm={async () => {
              const ok = await removeClient.run()
              if (ok) navigate('/clients', { replace: true })
            }}
          />
        </div>
      </div>
      <ErrorBanner error={removeClient.error} />

      <div className="detail-grid">
        <div className="card">
          <h2>Details</h2>
          <dl className="details">
            <dt>Status</dt>
            <dd>
              <StatusBadge status={c.status} />
            </dd>
            <dt>Email</dt>
            <dd>{c.email ? <a href={`mailto:${c.email}`}>{c.email}</a> : '—'}</dd>
            <dt>Phone</dt>
            <dd>{c.phone ? <a href={`tel:${c.phone}`}>{c.phone}</a> : '—'}</dd>
            <dt>Address</dt>
            <dd>{c.address ?? '—'}</dd>
            <dt>Tags</dt>
            <dd>
              {c.tags.length === 0
                ? '—'
                : c.tags.map((t) => (
                    <span key={t} className="tag tag-static">
                      {t}
                    </span>
                  ))}
            </dd>
            <dt>Notes</dt>
            <dd className="pre">{c.notes ?? '—'}</dd>
            <dt>Added</dt>
            <dd>
              {formatDateTime(c.createdAt)} by {c.createdBy}
            </dd>
            <dt>Last updated</dt>
            <dd>{formatDateTime(c.updatedAt)}</dd>
          </dl>
        </div>

        <div className="card">
          <h2>History &amp; notes</h2>
          <form onSubmit={submitNote} className="note-form">
            <label htmlFor="note" className="sr-only">
              New note
            </label>
            <textarea
              id="note"
              rows={3}
              maxLength={5000}
              placeholder="Add a note (e.g. call summary)…"
              value={noteText}
              onChange={(e) => setNoteText(e.target.value)}
            />
            <ErrorBanner error={addNote.error} />
            <button type="submit" className="btn btn-primary" disabled={addNote.pending || !noteText.trim()}>
              {addNote.pending ? 'Adding…' : 'Add note'}
            </button>
          </form>

          <ErrorBanner error={notes.error ?? removeNote.error} onRetry={notes.error ? notes.reload : undefined} />
          {notes.loading && !notes.data && <Spinner label="Loading notes…" />}
          {notes.data && notes.data.length === 0 && <EmptyState title="No notes yet." />}
          <ol className="timeline">
            {(notes.data ?? []).map((n) => (
              <li key={n.id} className="timeline-item">
                <div className="timeline-meta">
                  <strong>{n.authorName}</strong>
                  <time dateTime={n.createdAt}>{formatDateTime(n.createdAt)}</time>
                </div>
                <p className="pre">{n.body}</p>
                {(n.authorId === me.id || me.role === 'ADMIN') && (
                  <ConfirmButton
                    label="Delete note"
                    className="btn btn-link"
                    confirmLabel="Delete note?"
                    onConfirm={async () => {
                      await removeNote.run(n.id)
                      notes.reload()
                    }}
                  />
                )}
              </li>
            ))}
          </ol>
        </div>
      </div>

      <ClientCasesPanel client={c} onClientChanged={client.setData} />
    </section>
  )
}
