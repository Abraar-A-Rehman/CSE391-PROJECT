import { useState } from 'react'
import { auditApi } from '../api/endpoints'
import { AUDIT_ACTIONS, type AuditAction } from '../api/types'
import { EmptyState, ErrorBanner, Spinner } from '../components/Feedback'
import { Pagination } from '../components/Pagination'
import { useAsync } from '../hooks/useAsync'
import { actionLabel, formatDateTime } from '../utils/format'

function describeChanges(changes: string | null): string | null {
  if (!changes) return null
  try {
    const parsed: unknown = JSON.parse(changes)
    if (typeof parsed !== 'object' || parsed === null) return null
    return Object.keys(parsed).join(', ')
  } catch {
    return null
  }
}

/** Admin only, read-only view of the firm's audit history. */
export function AuditLogPage() {
  const [action, setAction] = useState<AuditAction | ''>('')
  const [page, setPage] = useState(0)
  const logs = useAsync(() => auditApi.search({ action, page, size: 50 }), [action, page])

  return (
    <section>
      <h1>Audit log</h1>
      <p className="muted">Every client creation, update and deletion in your firm. Records cannot be edited or deleted.</p>
      <div className="toolbar">
        <select
          aria-label="Filter by action"
          value={action}
          onChange={(e) => {
            setAction(AUDIT_ACTIONS.find((a) => a === e.target.value) ?? '')
            setPage(0)
          }}
        >
          <option value="">All actions</option>
          {AUDIT_ACTIONS.map((a) => (
            <option key={a} value={a}>
              {actionLabel(a)}
            </option>
          ))}
        </select>
      </div>
      <ErrorBanner error={logs.error} onRetry={logs.reload} />
      {logs.loading && !logs.data && <Spinner />}
      {logs.data && logs.data.items.length === 0 && <EmptyState title="No audit records yet." />}
      {logs.data && logs.data.items.length > 0 && (
        <>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>When</th>
                  <th>User</th>
                  <th>Action</th>
                  <th>Record</th>
                  <th className="hide-sm">Changed fields</th>
                </tr>
              </thead>
              <tbody>
                {logs.data.items.map((a) => (
                  <tr key={a.id}>
                    <td>{formatDateTime(a.createdAt)}</td>
                    <td>
                      {a.actorName}
                      <div className="muted small">{a.actorEmail}</div>
                    </td>
                    <td>
                      <span className={`badge badge-${a.action.toLowerCase().replace('client_', '')}`}>{actionLabel(a.action)}</span>
                    </td>
                    <td>
                      {a.entityLabel} <span className="muted small">#{a.entityId}</span>
                    </td>
                    <td className="hide-sm">{describeChanges(a.changes) ?? '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={logs.data.page} totalPages={logs.data.totalPages} onChange={setPage} />
        </>
      )}
    </section>
  )
}
