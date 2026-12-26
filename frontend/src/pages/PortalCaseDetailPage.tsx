import { Link, useParams } from 'react-router'
import { portalApi } from '../api/endpoints'
import { CaseProgress } from '../components/cases/CaseProgress'
import { CaseTimeline } from '../components/cases/CaseTimeline'
import { EmptyState, ErrorBanner, Spinner } from '../components/Feedback'
import { useAsync } from '../hooks/useAsync'
import { formatDateTime, formatDay } from '../utils/format'

/** Client portal: one case, its progress and the history entries shared with the client. Read-only. */
export function PortalCaseDetailPage() {
  const caseId = Number(useParams().id)
  const detail = useAsync(() => portalApi.case(caseId), [caseId])

  if (detail.loading && !detail.data) return <Spinner />
  if (detail.error)
    return (
      <section>
        <p>
          <Link to="/portal">← Your cases</Link>
        </p>
        <ErrorBanner error={detail.error} onRetry={detail.error.status === 404 ? undefined : detail.reload} />
      </section>
    )
  if (!detail.data) return null
  const k = detail.data.caseInfo

  return (
    <section>
      <p>
        <Link to="/portal">← Your cases</Link>
      </p>
      <p className="case-ref case-ref-large">{k.reference}</p>
      <h1>{k.title}</h1>
      <p className="muted">{k.caseType}</p>

      <div className="card">
        <h2>Progress</h2>
        <CaseProgress status={k.status} progress={k.progress} />
        <p className="muted small">
          Current stage: <strong>{k.statusLabel}</strong> ({k.progress}%)
          {k.status === 'AWAITING_CLIENT' ? ' · We are waiting for something from you. See the latest update below.' : ''}
        </p>
      </div>

      <div className="detail-grid">
        <div className="card">
          <h2>About this case</h2>
          <dl className="details">
            <dt>Case id</dt>
            <dd className="case-ref">{k.reference}</dd>
            <dt>Your contact</dt>
            <dd>{k.contactName ?? '—'}</dd>
            <dt>Due date</dt>
            <dd>{k.dueDate ? formatDay(k.dueDate) : '—'}</dd>
            <dt>Description</dt>
            <dd className="pre">{k.description ?? '—'}</dd>
            <dt>Opened</dt>
            <dd>{formatDateTime(k.createdAt)}</dd>
            <dt>Last updated</dt>
            <dd>{formatDateTime(k.updatedAt)}</dd>
          </dl>
        </div>
        <div className="card">
          <h2>Updates</h2>
          {detail.data.history.length === 0 ? <EmptyState title="No updates yet." /> : <CaseTimeline events={detail.data.history} />}
        </div>
      </div>
    </section>
  )
}
