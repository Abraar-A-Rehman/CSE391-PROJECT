import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router'
import { casesApi } from '../api/endpoints'
import { CASE_STATUSES } from '../api/types'
import { CaseProgress } from '../components/cases/CaseProgress'
import { ArchivedBadge, CaseStatusBadge } from '../components/cases/CaseStatusBadge'
import { CaseTimeline } from '../components/cases/CaseTimeline'
import { EmptyState, ErrorBanner, Spinner } from '../components/Feedback'
import { useAsync, useMutation } from '../hooks/useAsync'
import { caseStatusLabel, formatDateTime, formatDay } from '../utils/format'

export function CaseDetailPage() {
  const caseId = Number(useParams().id)
  const kase = useAsync(() => casesApi.get(caseId), [caseId])
  const history = useAsync(() => casesApi.history(caseId), [caseId])
  const [noteText, setNoteText] = useState('')
  const [shareWithClient, setShareWithClient] = useState(false)

  const changeStatus = useMutation((s: (typeof CASE_STATUSES)[number]) => casesApi.changeStatus(caseId, s))
  const addNote = useMutation((body: string, visible: boolean) => casesApi.addNote(caseId, body, visible))
  const archive = useMutation(() => (kase.data?.archived ? casesApi.restore(caseId) : casesApi.archive(caseId)))

  const afterChange = (updated: Awaited<ReturnType<typeof casesApi.get>> | undefined) => {
    if (updated) {
      kase.setData(updated)
      history.reload()
    }
  }

  const submitNote = async (e: FormEvent) => {
    e.preventDefault()
    const event = await addNote.run(noteText, shareWithClient)
    if (event) {
      setNoteText('')
      setShareWithClient(false)
      history.setData([event, ...(history.data ?? [])])
    }
  }

  if (kase.loading && !kase.data) return <Spinner />
  if (kase.error)
    return (
      <section>
        <p>
          <Link to="/cases">← All cases</Link>
        </p>
        <ErrorBanner error={kase.error} onRetry={kase.error.status === 404 ? undefined : kase.reload} />
      </section>
    )
  if (!kase.data) return null
  const k = kase.data
  const current = CASE_STATUSES.indexOf(k.status)
  const nextStatus = CASE_STATUSES[current + 1]

  return (
    <section>
      <p>
        <Link to="/cases">← All cases</Link>
      </p>
      <div className="page-header">
        <div>
          <p className="case-ref case-ref-large">{k.reference}</p>
          <h1>
            {k.title} {k.archived && <ArchivedBadge />}
          </h1>
          <p className="muted">
            {k.caseType.name} for <Link to={`/clients/${k.client.id}`}>{k.client.name}</Link>
          </p>
        </div>
        <div className="actions">
          {!k.archived && (
            <Link to={`/cases/${k.id}/edit`} className="btn">
              Edit
            </Link>
          )}
          <button type="button" className="btn" disabled={archive.pending} onClick={async () => afterChange(await archive.run())}>
            {k.archived ? 'Restore case' : 'Archive case'}
          </button>
        </div>
      </div>
      <ErrorBanner error={archive.error ?? changeStatus.error} />
      {k.archived && (
        <div className="alert alert-info" role="status">
          This case is archived{k.archivedAt ? ` (since ${formatDateTime(k.archivedAt)})` : ''}. It is read-only until it is restored.
        </div>
      )}

      <div className="card">
        <h2>Progress</h2>
        <CaseProgress status={k.status} progress={k.progress} />
        {!k.archived && (
          <div className="actions progress-actions">
            {nextStatus && (
              <button
                type="button"
                className="btn btn-primary btn-small"
                disabled={changeStatus.pending}
                onClick={async () => afterChange(await changeStatus.run(nextStatus))}
              >
                Move to “{caseStatusLabel(nextStatus)}”
              </button>
            )}
            <label className="sr-only" htmlFor="stage">
              Set stage
            </label>
            <select
              id="stage"
              value={k.status}
              disabled={changeStatus.pending}
              onChange={async (e) => {
                const s = CASE_STATUSES.find((x) => x === e.target.value)
                if (s) afterChange(await changeStatus.run(s))
              }}
            >
              {CASE_STATUSES.map((s) => (
                <option key={s} value={s}>
                  {caseStatusLabel(s)}
                </option>
              ))}
            </select>
          </div>
        )}
      </div>

      <div className="detail-grid">
        <div className="card">
          <h2>Details</h2>
          <dl className="details">
            <dt>Case id</dt>
            <dd className="case-ref">{k.reference}</dd>
            <dt>Stage</dt>
            <dd>
              <CaseStatusBadge status={k.status} /> ({k.progress}%)
            </dd>
            <dt>Client</dt>
            <dd>
              <Link to={`/clients/${k.client.id}`}>{k.client.name}</Link>
            </dd>
            <dt>Type</dt>
            <dd>{k.caseType.name}</dd>
            <dt>Assigned to</dt>
            <dd>{k.assignedTo?.name ?? '—'}</dd>
            <dt>Due date</dt>
            <dd>{k.dueDate ? formatDay(k.dueDate) : '—'}</dd>
            <dt>Description</dt>
            <dd className="pre">{k.description ?? '—'}</dd>
            <dt>Opened</dt>
            <dd>
              {formatDateTime(k.createdAt)} by {k.createdBy}
            </dd>
            <dt>Last updated</dt>
            <dd>{formatDateTime(k.updatedAt)}</dd>
          </dl>
        </div>

        <div className="card">
          <h2>Case history</h2>
          {!k.archived && (
            <form onSubmit={submitNote} className="note-form">
              <label htmlFor="case-note" className="sr-only">
                New note
              </label>
              <textarea
                id="case-note"
                rows={3}
                maxLength={5000}
                placeholder="Add a note to the history…"
                value={noteText}
                onChange={(e) => setNoteText(e.target.value)}
              />
              <label className="checkbox">
                <input type="checkbox" checked={shareWithClient} onChange={(e) => setShareWithClient(e.target.checked)} /> Visible to the
                client in the portal
              </label>
              <ErrorBanner error={addNote.error} />
              <button type="submit" className="btn btn-primary" disabled={addNote.pending || !noteText.trim()}>
                {addNote.pending ? 'Adding…' : 'Add note'}
              </button>
            </form>
          )}
          <ErrorBanner error={history.error} onRetry={history.reload} />
          {history.loading && !history.data && <Spinner label="Loading history…" />}
          {history.data && history.data.length === 0 && <EmptyState title="No history yet." />}
          {history.data && <CaseTimeline events={history.data} showVisibility />}
        </div>
      </div>
    </section>
  )
}
