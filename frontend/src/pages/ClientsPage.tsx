import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { clientsApi } from '../api/endpoints'
import { CLIENT_STATUSES, type ArchiveView, type ClientStatus } from '../api/types'
import { ArchivedBadge } from '../components/cases/CaseStatusBadge'
import { EmptyState, ErrorBanner, Spinner } from '../components/Feedback'
import { Pagination } from '../components/Pagination'
import { StatusBadge } from '../components/StatusBadge'
import { useAsync } from '../hooks/useAsync'
import { formatDate, statusLabel } from '../utils/format'

function isStatus(v: string | null): v is ClientStatus {
  return v !== null && (CLIENT_STATUSES as readonly string[]).includes(v)
}

/** Client list with search (name or company), status/tag filters and paging. Filters live in the URL. */
export function ClientsPage() {
  const [params, setParams] = useSearchParams()
  const q = params.get('q') ?? ''
  const statusParam = params.get('status')
  const status: ClientStatus | '' = isStatus(statusParam) ? statusParam : ''
  const tag = params.get('tag') ?? ''
  const archivedParam = params.get('archived')
  const archived: ArchiveView = archivedParam === 'true' || archivedParam === 'all' ? archivedParam : 'false'
  const page = Number(params.get('page') ?? '0') || 0

  const [search, setSearch] = useState(q)
  useEffect(() => setSearch(q), [q])

  // Debounce typing so we do not send a request on every key press.
  useEffect(() => {
    if (search === q) return
    const t = setTimeout(() => update({ q: search, page: '' }), 300)
    return () => clearTimeout(t)
  }, [search])

  const clients = useAsync(() => clientsApi.search({ q, status, tag, archived, page, size: 20 }), [q, status, tag, archived, page])
  const tags = useAsync(() => clientsApi.tags(), [])

  function update(changes: Record<string, string>) {
    const next = new URLSearchParams(params)
    Object.entries(changes).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)))
    setParams(next, { replace: true })
  }

  const filtered = Boolean(q || status || tag || archived !== 'false')

  return (
    <section>
      <div className="page-header">
        <h1>Clients</h1>
        <Link to="/clients/new" className="btn btn-primary">
          Add client
        </Link>
      </div>

      <div className="toolbar">
        <input
          type="search"
          aria-label="Search clients by name or company"
          placeholder="Search by name or company"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <select aria-label="Filter by status" value={status} onChange={(e) => update({ status: e.target.value, page: '' })}>
          <option value="">All statuses</option>
          {CLIENT_STATUSES.map((s) => (
            <option key={s} value={s}>
              {statusLabel(s)}
            </option>
          ))}
        </select>
        <select
          aria-label="Active or archived clients"
          value={archived}
          onChange={(e) => update({ archived: e.target.value === 'false' ? '' : e.target.value, page: '' })}
        >
          <option value="false">Active clients</option>
          <option value="true">Archived clients</option>
          <option value="all">Active and archived</option>
        </select>
        <select aria-label="Filter by tag" value={tag} onChange={(e) => update({ tag: e.target.value, page: '' })}>
          <option value="">All tags</option>
          {(tags.data ?? []).map((t) => (
            <option key={t} value={t}>
              {t}
            </option>
          ))}
        </select>
      </div>

      <ErrorBanner error={clients.error} onRetry={clients.reload} />
      {clients.loading && !clients.data && <Spinner />}

      {clients.data && clients.data.items.length === 0 && (
        <EmptyState title={filtered ? 'No clients match your search.' : 'No clients yet.'}>
          {!filtered && <Link to="/clients/new">Add your first client</Link>}
        </EmptyState>
      )}

      {clients.data && clients.data.items.length > 0 && (
        <>
          <p className="muted small">
            {clients.data.totalItems} client{clients.data.totalItems === 1 ? '' : 's'}
            {clients.loading ? ' · updating…' : ''}
          </p>
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Company</th>
                  <th className="hide-sm">Email</th>
                  <th className="hide-sm">Phone</th>
                  <th>Status</th>
                  <th className="hide-sm">Tags</th>
                  <th className="hide-sm">Updated</th>
                </tr>
              </thead>
              <tbody>
                {clients.data.items.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <Link to={`/clients/${c.id}`}>{c.name}</Link>
                      {c.archived && <ArchivedBadge />}
                    </td>
                    <td>{c.company ?? '—'}</td>
                    <td className="hide-sm">{c.email ?? '—'}</td>
                    <td className="hide-sm">{c.phone ?? '—'}</td>
                    <td>
                      <StatusBadge status={c.status} />
                    </td>
                    <td className="hide-sm">
                      {c.tags.map((t) => (
                        <span key={t} className="tag tag-static">
                          {t}
                        </span>
                      ))}
                    </td>
                    <td className="hide-sm">{formatDate(c.updatedAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={clients.data.page} totalPages={clients.data.totalPages} onChange={(p) => update({ page: String(p) })} />
        </>
      )}
    </section>
  )
}
