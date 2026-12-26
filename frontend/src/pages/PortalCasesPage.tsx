import { Link } from 'react-router'
import { portalApi } from '../api/endpoints'
import { useCurrentUser } from '../auth/AuthContext'
import { CaseProgress } from '../components/cases/CaseProgress'
import { CaseStatusBadge } from '../components/cases/CaseStatusBadge'
import { EmptyState, ErrorBanner, Spinner } from '../components/Feedback'
import { useAsync } from '../hooks/useAsync'
import { formatDate, formatDay } from '../utils/format'

/** Client portal home: the signed-in client's cases and how far along each one is. */
export function PortalCasesPage() {
  const me = useCurrentUser()
  const cases = useAsync(() => portalApi.cases(), [])

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Your cases</h1>
          <p className="muted">
            {me.client?.name} · with {me.firm.name}
          </p>
        </div>
      </div>
      <ErrorBanner error={cases.error} onRetry={cases.reload} />
      {cases.loading && !cases.data && <Spinner />}
      {cases.data && cases.data.length === 0 && (
        <EmptyState title="You have no open cases.">
          <p className="muted small">When {me.firm.name} opens a case for you, it will appear here.</p>
        </EmptyState>
      )}
      <div className="portal-grid">
        {(cases.data ?? []).map((k) => (
          <Link key={k.id} to={`/portal/cases/${k.id}`} className="card portal-card">
            <p className="case-ref">{k.reference}</p>
            <h2>{k.title}</h2>
            <p className="muted small">{k.caseType}</p>
            <p>
              <CaseStatusBadge status={k.status} /> <span className="muted small">{k.progress}% complete</span>
            </p>
            <CaseProgress status={k.status} progress={k.progress} compact />
            <p className="muted small">
              {k.contactName ? `Your contact: ${k.contactName} · ` : ''}
              {k.dueDate ? `Due ${formatDay(k.dueDate)} · ` : ''}
              Updated {formatDate(k.updatedAt)}
            </p>
          </Link>
        ))}
      </div>
    </section>
  )
}
