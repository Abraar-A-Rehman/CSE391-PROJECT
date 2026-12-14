import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { caseTypesApi, casesApi } from '../api/endpoints'
import { CASE_STATUSES, type ArchiveView, type CaseStatus } from '../api/types'
import { CaseProgress } from '../components/cases/CaseProgress'
import { ArchivedBadge, CaseStatusBadge } from '../components/cases/CaseStatusBadge'
import { EmptyState, ErrorBanner, Spinner } from '../components/Feedback'
import { Pagination } from '../components/Pagination'
import { useAsync } from '../hooks/useAsync'
import { caseStatusLabel, formatDate, formatDay } from '../utils/format'

function isStatus(v: string | null): v is CaseStatus {
  return v !== null && (CASE_STATUSES as readonly string[]).includes(v)
}

function isView(v: string | null): v is ArchiveView {
  return v === 'true' || v === 'all'
}

/** All cases of the firm, with search, filters, and Active / Archived tabs. Filters live in the URL. */
export function CasesPage() {
  const [params, setParams] = useSearchParams()
  const q = params.get('q') ?? ''
  const statusParam = params.get('status')
  const status: CaseStatus | '' = isStatus(statusParam) ? statusParam : ''
  const typeId = Number(params.get('typeId') ?? '') || ''
  const viewParam = params.get('archived')
  const view: ArchiveView = isView(viewParam) ? viewParam : 'false'
  const page = Number(params.get('page') ?? '0') || 0

  const [search, setSearch] = useState(q)
  useEffect(() => setSearch(q), [q])
  useEffect(() => {
    if (search === q) return
    const t = setTimeout(() => update({ q: search, page: '' }), 300)
    return () => clearTimeout(t)
  }, [search])

  const cases = useAsync(() => casesApi.search({ q, status, typeId, archived: view, page, size: 20 }), [q, status, typeId, view, page])
  const types = useAsync(() => caseTypesApi.list(), [])

  function update(changes: Record<string, string>) {
    const next = new URLSearchParams(params)
    Object.entries(changes).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)))
    setParams(next, { replace: true })
  }

  const filtered = Boolean(q || status || typeId)

  return (
    <section>
      <div className="page-header">
        <h1>Cases</h1>
        <Link to="/cases/new" className="btn btn-primary">
          New case
        </Link>
      </div>

      <div className="tabs" role="tablist" aria-label="Which cases">
        {(
          [
            ['false', 'Active'],
            ['true', 'Archived'],
            ['all', 'All'],
          ] as const
        ).map(([value, label]) => (
          <button
            key={value}
            type="button"
            role="tab"
            aria-selected={view === value}
            className={`tab${view === value ? ' tab-active' : ''}`}
            onClick={() => update({ archived: value === 'false' ? '' : value, page: '' })}
          >
            {label}
          </button>
        ))}
      </div>

      <div className="toolbar">
        <input
          type="search"
          aria-label="Search cases by reference, title or client"
          placeholder="Search by case id, title or client"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <select aria-label="Filter by status" value={status} onChange={(e) => update({ status: e.target.value, page: '' })}>
          <option value="">All stages</option>
          {CASE_STATUSES.map((s) => (
            <option key={s} value={s}>
              {caseStatusLabel(s)}
            </option>
          ))}
        </select>
        <select aria-label="Filter by case type" value={typeId} onChange={(e) => update({ typeId: e.target.value, page: '' })}>
          <option value="">All case types</option>
          {(types.data ?? []).map((t) => (
            <option key={t.id} value={t.id}>
              {t.name}
              {t.active ? '' : ' (inactive)'}
            </option>
          ))}
        </select>
      </div>

      <ErrorBanner error={cases.error} onRetry={cases.reload} />
      {cases.loading && !cases.data && <Spinner />}

      {cases.data && cases.data.items.length === 0 && (
        <EmptyState title={filtered ? 'No cases match your search.' : view === 'true' ? 'No archived cases.' : 'No cases yet.'}>
          {!filtered && view === 'false' && <Link to="/cases/new">Open the first case</Link>}
        </EmptyState>
      )}

      {cases.data && cases.data.items.length > 0 && (
        <>
          <p className="muted small">
            {cases.data.totalItems} case{cases.data.totalItems === 1 ? '' : 's'}
            {cases.loading ? ' · updating…' : ''}
          </p>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Case</th>
                  <th>Client</th>
                  <th className="hide-sm">Type</th>
                  <th>Progress</th>
                  <th className="hide-sm">Assigned to</th>
                  <th className="hide-sm">Due</th>
                  <th className="hide-sm">Updated</th>
                </tr>
              </thead>
              <tbody>
                {cases.data.items.map((k) => (
                  <tr key={k.id}>
                    <td>
                      <Link to={`/cases/${k.id}`}>
                        <span className="case-ref">{k.reference}</span>
                        <br />
                        {k.title}
                      </Link>
                      {k.archived && <ArchivedBadge />}
                    </td>
                    <td>
                      <Link to={`/clients/${k.client.id}`}>{k.client.name}</Link>
                    </td>
                    <td className="hide-sm">{k.caseType.name}</td>
                    <td className="progress-cell">
                      <CaseStatusBadge status={k.status} />
                      <CaseProgress status={k.status} progress={k.progress} compact />
                    </td>
                    <td className="hide-sm">{k.assignedTo?.name ?? '—'}</td>
                    <td className="hide-sm">{k.dueDate ? formatDay(k.dueDate) : '—'}</td>
                    <td className="hide-sm">{formatDate(k.updatedAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={cases.data.page} totalPages={cases.data.totalPages} onChange={(p) => update({ page: String(p) })} />
        </>
      )}
    </section>
  )
}
