import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { clientsApi } from '../api/endpoints'
import { CLIENT_STATUSES, type Client, type ClientInput, type ClientStatus } from '../api/types'
import { useAsync, useMutation } from '../hooks/useAsync'
import { statusLabel, timeAgo } from '../utils/format'
import { Avatar } from './Avatar'
import { ArchivedBadge } from './cases/CaseStatusBadge'
import { CopyButton } from './CopyButton'
import { ErrorBanner } from './Feedback'
import { Icon } from './Icon'
import { Drawer } from './Modal'
import { Skeleton } from './Skeleton'
import { StatusBadge } from './StatusBadge'
import { useToast } from './Toast'

function toInput(c: Client, status: ClientStatus): ClientInput {
  return {
    name: c.name,
    company: c.company ?? '',
    email: c.email ?? '',
    phone: c.phone ?? '',
    address: c.address ?? '',
    notes: c.notes ?? '',
    tags: c.tags,
    status,
    version: c.version,
  }
}

interface Props {
  clientId: number
  onClose: () => void
  /** Called after the client changed, so the list can refresh. */
  onChanged: () => void
}

/** Slide-over panel: see a client, change its status and add a note without leaving the list. */
export function ClientQuickView({ clientId, onClose, onChanged }: Props) {
  const toast = useToast()
  const client = useAsync(() => clientsApi.get(clientId), [clientId])
  const notes = useAsync(() => clientsApi.notes(clientId), [clientId])
  const [noteText, setNoteText] = useState('')

  const changeStatus = useMutation((c: Client, s: ClientStatus) => clientsApi.update(c.id, toInput(c, s)))
  const addNote = useMutation((body: string) => clientsApi.addNote(clientId, body))

  const c = client.data

  const setStatus = async (s: ClientStatus) => {
    if (!c || s === c.status) return
    const updated = await changeStatus.run(c, s)
    if (updated) {
      client.setData(updated)
      toast.success(`${updated.name} is now ${statusLabel(s).toLowerCase()}.`)
      onChanged()
    }
  }

  const submitNote = async (e: FormEvent) => {
    e.preventDefault()
    const note = await addNote.run(noteText)
    if (note) {
      setNoteText('')
      notes.setData([note, ...(notes.data ?? [])])
      toast.success('Note added.')
    }
  }

  return (
    <Drawer
      label={c ? `Quick view: ${c.name}` : 'Client quick view'}
      onClose={onClose}
      header={
        c ? (
          <div style={{ display: 'flex', gap: '0.75rem', alignItems: 'center' }}>
            <Avatar name={c.name} large />
            <div style={{ minWidth: 0 }}>
              <h2>{c.name}</h2>
              <div className="muted small">{c.company ?? 'No company'}</div>
            </div>
          </div>
        ) : (
          <Skeleton width="60%" height="1.4rem" />
        )
      }
      footer={
        c && (
          <>
            {!c.archived && (
              <Link to={`/clients/${c.id}/edit`} className="btn">
                <Icon name="edit" size={15} /> Edit
              </Link>
            )}
            <Link to={`/clients/${c.id}`} className="btn btn-primary">
              Open full page <Icon name="external" size={15} />
            </Link>
          </>
        )
      }
    >
      <ErrorBanner error={client.error} onRetry={client.reload} />
      {!c && !client.error && (
        <div style={{ display: 'grid', gap: '0.75rem' }}>
          <Skeleton />
          <Skeleton width="70%" />
          <Skeleton width="85%" />
        </div>
      )}
      {c && (
        <>
          {c.archived && (
            <div className="alert alert-info" role="status">
              <ArchivedBadge /> This client is read-only. Open the full page to restore it.
            </div>
          )}
          <div className="drawer-section">
            <h3>Status</h3>
            <div className="segmented" role="group" aria-label="Change status">
              {CLIENT_STATUSES.map((s) => (
                <button key={s} type="button" aria-pressed={c.status === s} disabled={c.archived || changeStatus.pending} onClick={() => setStatus(s)}>
                  <span className={`dot dot-${s.toLowerCase()}`} aria-hidden="true" />
                  {statusLabel(s)}
                </button>
              ))}
            </div>
            <ErrorBanner error={changeStatus.error} />
          </div>

          <div className="drawer-section">
            <h3>Contact</h3>
            <dl className="details">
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
                      <span key={t} className="tag">
                        {t}
                      </span>
                    ))}
              </dd>
              <dt>Updated</dt>
              <dd>{timeAgo(c.updatedAt)}</dd>
            </dl>
          </div>

          <div className="drawer-section">
            <h3>Notes</h3>
            {!c.archived && (
              <form onSubmit={submitNote} className="note-form">
                <label htmlFor="quick-note" className="sr-only">
                  New note
                </label>
                <textarea
                  id="quick-note"
                  rows={2}
                  maxLength={5000}
                  placeholder="Add a quick note…"
                  value={noteText}
                  onChange={(e) => setNoteText(e.target.value)}
                />
                <ErrorBanner error={addNote.error} />
                <div>
                  <button type="submit" className="btn btn-primary btn-small" disabled={addNote.pending || !noteText.trim()}>
                    {addNote.pending ? 'Adding…' : 'Add note'}
                  </button>
                </div>
              </form>
            )}
            {notes.data && notes.data.length === 0 && <p className="muted small">No notes yet.</p>}
            <ol className="timeline">
              {(notes.data ?? []).slice(0, 4).map((n) => (
                <li key={n.id} className="timeline-item">
                  <div className="timeline-meta">
                    <strong>{n.authorName}</strong>
                    <time dateTime={n.createdAt}>{timeAgo(n.createdAt)}</time>
                  </div>
                  <p className="pre small">{n.body}</p>
                </li>
              ))}
            </ol>
            {notes.data && notes.data.length > 4 && (
              <Link to={`/clients/${c.id}`} className="small">
                See all {notes.data.length} notes
              </Link>
            )}
          </div>
          <p className="muted small">
            Current status: <StatusBadge status={c.status} />
          </p>
        </>
      )}
    </Drawer>
  )
}
