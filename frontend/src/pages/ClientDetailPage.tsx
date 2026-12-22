import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { clientsApi } from '../api/endpoints'
import { useCurrentUser } from '../auth/AuthContext'
import { Avatar } from '../components/Avatar'
import { ArchivedBadge } from '../components/cases/CaseStatusBadge'
import { ClientCasesPanel } from '../components/cases/ClientCasesPanel'
import { ConfirmButton } from '../components/ConfirmButton'
import { CopyButton } from '../components/CopyButton'
import { EmptyState, ErrorBanner, Spinner } from '../components/Feedback'
import { Icon } from '../components/Icon'
import { Skeleton } from '../components/Skeleton'
import { StatusBadge } from '../components/StatusBadge'
import { useToast } from '../components/Toast'
import { useAsync, useMutation } from '../hooks/useAsync'
import { formatDateTime, timeAgo } from '../utils/format'

export function ClientDetailPage() {
  const clientId = Number(useParams().id)
  const me = useCurrentUser()
  const navigate = useNavigate()
  const toast = useToast()
  const client = useAsync(() => clientsApi.get(clientId), [clientId])
  const notes = useAsync(() => clientsApi.notes(clientId), [clientId])
  const [noteText, setNoteText] = useState('')

  const addNote = useMutation((body: string) => clientsApi.addNote(clientId, body))
  const removeNote = useMutation(async (noteId: number) => {
    await clientsApi.removeNote(clientId, noteId)
    return true
  })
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
      toast.success('Note added.')
    }
  }

  if (client.loading && !client.data)
    return (
      <section aria-busy="true">
        <Spinner />
        <div className="detail-grid" aria-hidden="true">
          <div className="card" style={{ display: 'grid', gap: '0.8rem' }}>
            <Skeleton width="40%" />
            <Skeleton />
            <Skeleton width="75%" />
            <Skeleton width="60%" />
          </div>
          <div className="card" style={{ display: 'grid', gap: '0.8rem' }}>
            <Skeleton height="4rem" />
            <Skeleton width="80%" />
          </div>
        </div>
      </section>
    )
  if (client.error)
    return (
      <section>
        <p>
          <Link to="/clients" className="back-link">
            <Icon name="chevronLeft" size={16} /> All clients
          </Link>
        </p>
        <ErrorBanner error={client.error} onRetry={client.error.status === 404 ? undefined : client.reload} />
      </section>
    )
  if (!client.data) return null
  const c = client.data

  return (
    <section>
      <p>
        <Link to="/clients" className="back-link">
          <Icon name="chevronLeft" size={16} /> All clients
        </Link>
      </p>
      <div className="page-header">
        <div style={{ display: 'flex', gap: '0.9rem', alignItems: 'center' }}>
          <Avatar name={c.name} large />
          <div>
            <h1 style={{ marginBottom: 0 }}>{c.name}</h1>
            <p className="muted">
              {c.company ?? 'No company'} · <StatusBadge status={c.status} /> {c.archived && <ArchivedBadge />}
            </p>
          </div>
        </div>
        <div className="actions">
          {!c.archived && (
            <Link to={`/clients/${c.id}/edit`} className="btn">
              <Icon name="edit" size={15} /> Edit
            </Link>
          )}
          <ConfirmButton
            label="Delete"
            confirmLabel="Delete this client and its notes?"
            description={
              <>
                This permanently removes <strong>{c.name}</strong> and all of their notes. The audit log keeps a record of the deletion. Clients
                with cases or a portal login cannot be deleted: archive them instead.
              </>
            }
            disabled={removeClient.pending}
            onConfirm={async () => {
              const ok = await removeClient.run()
              if (ok) {
                toast.success(`${c.name} was deleted.`)
                navigate('/clients', { replace: true })
              }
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
            <dd>
              {c.email ? (
                <span className="copy-row">
                  <a href={`mailto:${c.email}`}>{c.email}</a>
                  <CopyButton value={c.email} label="email" />
                </span>
              ) : (
                '—'
              )}
            </dd>
            <dt>Phone</dt>
            <dd>
              {c.phone ? (
                <span className="copy-row">
                  <a href={`tel:${c.phone}`}>{c.phone}</a>
                  <CopyButton value={c.phone} label="phone number" />
                </span>
              ) : (
                '—'
              )}
            </dd>
            <dt>Address</dt>
            <dd>{c.address ?? '—'}</dd>
            <dt>Tags</dt>
            <dd>
              {c.tags.length === 0
                ? '—'
                : c.tags.map((t) => (
                    <Link key={t} to={`/clients?tag=${encodeURIComponent(t)}`} className="tag" title={`Show clients tagged ${t}`}>
                      {t}
                    </Link>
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
              placeholder="Add a note (e.g. call summary)… Ctrl+Enter to save"
              value={noteText}
              onChange={(e) => setNoteText(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) e.currentTarget.form?.requestSubmit()
              }}
            />
            <ErrorBanner error={addNote.error} />
            <div className="form-actions">
              <button type="submit" className="btn btn-primary" disabled={addNote.pending || !noteText.trim()}>
                {addNote.pending ? 'Adding…' : 'Add note'}
              </button>
              <span className={`counter${noteText.length > 4800 ? ' counter-warn' : ''}`}>{noteText.length} / 5000</span>
            </div>
          </form>

          <ErrorBanner error={notes.error ?? removeNote.error} onRetry={notes.error ? notes.reload : undefined} />
          {notes.loading && !notes.data && <Spinner label="Loading notes…" />}
          {notes.data && notes.data.length === 0 && <EmptyState title="No notes yet." />}
          <ol className="timeline">
            {(notes.data ?? []).map((n) => (
              <li key={n.id} className="timeline-item">
                <div className="timeline-meta">
                  <Avatar name={n.authorName} />
                  <strong>{n.authorName}</strong>
                  <time dateTime={n.createdAt} title={formatDateTime(n.createdAt)}>
                    {formatDateTime(n.createdAt)} · {timeAgo(n.createdAt)}
                  </time>
                </div>
                <p className="pre">{n.body}</p>
                {(n.authorId === me.id || me.role === 'ADMIN') && (
                  <ConfirmButton
                    label="Delete note"
                    className="btn btn-link"
                    confirmLabel="Delete note?"
                    onConfirm={async () => {
                      if (await removeNote.run(n.id)) toast.success('Note deleted.')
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
