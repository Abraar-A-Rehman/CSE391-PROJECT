import { useEffect, useRef, useState, type MouseEvent } from 'react'
import { Link, useLocation, useSearchParams } from 'react-router'
import { clientsApi } from '../api/endpoints'
import { CLIENT_STATUSES, type ArchiveView, type ClientStatus } from '../api/types'
import { Avatar } from '../components/Avatar'
import { ArchivedBadge } from '../components/cases/CaseStatusBadge'
import { ClientQuickView } from '../components/ClientQuickView'
import { EmptyState, ErrorBanner } from '../components/Feedback'
import { Highlight } from '../components/Highlight'
import { Icon } from '../components/Icon'
import { Pagination } from '../components/Pagination'
import { SkeletonRows } from '../components/Skeleton'
import { StatusBadge } from '../components/StatusBadge'
import { useAsync } from '../hooks/useAsync'
import { formatDate, formatDateTime, statusLabel, timeAgo } from '../utils/format'

function isStatus(v: string | null): v is ClientStatus {
  return v !== null && (CLIENT_STATUSES as readonly string[]).includes(v)
}

type SortKey = 'name' | 'company' | 'status' | 'updatedAt' | 'createdAt'
const SORT_KEYS: readonly SortKey[] = ['name', 'company', 'status', 'updatedAt', 'createdAt']
const PAGE_SIZES = [10, 20, 50]
const COLUMNS = [undefined, undefined, 'hide-sm', 'hide-sm', undefined, 'hide-sm', 'hide-sm', undefined]

interface SortHeaderProps {
  k: SortKey
  label: string
  sort: SortKey
  direction: 'asc' | 'desc'
  onSort: (k: SortKey) => void
  className?: string
}

/** A column header that sorts the list when clicked (click again to reverse). */
function SortHeader({ k, label, sort, direction, onSort, className }: SortHeaderProps) {
  const active = sort === k
  return (
    <th className={className} aria-sort={active ? (direction === 'asc' ? 'ascending' : 'descending') : 'none'}>
      <button type="button" className="sort-btn" data-active={active} onClick={() => onSort(k)}>
        {label}
        <Icon name={active ? (direction === 'asc' ? 'arrowUp' : 'arrowDown') : 'sort'} size={13} />
      </button>
    </th>
  )
}

const WEEK_MS = 7 * 24 * 3600 * 1000

/**
 * Client list with live search (matches are highlighted), status/tag filters,
 * sortable columns, page size and a quick-view panel. All filters live in the URL,
 * so the back button and shared links keep them.
 */
export function ClientsPage() {
  const [params, setParams] = useSearchParams()
  const location = useLocation()
  const q = params.get('q') ?? ''
  const statusParam = params.get('status')
  const status: ClientStatus | '' = isStatus(statusParam) ? statusParam : ''
  const tag = params.get('tag') ?? ''
  const archivedParam = params.get('archived')
  const archived: ArchiveView = archivedParam === 'true' || archivedParam === 'all' ? archivedParam : 'false'
  const page = Number(params.get('page') ?? '0') || 0
  const sortParam = params.get('sort') as SortKey | null
  const sort: SortKey = sortParam && SORT_KEYS.includes(sortParam) ? sortParam : 'name'
  const direction: 'asc' | 'desc' = params.get('direction') === 'desc' ? 'desc' : 'asc'
  const sizeParam = Number(params.get('size'))
  const size = PAGE_SIZES.includes(sizeParam) ? sizeParam : 20

  const [search, setSearch] = useState(q)
  const [quickView, setQuickView] = useState<number | null>(null)
  const searchRef = useRef<HTMLInputElement>(null)
  useEffect(() => setSearch(q), [q])

  // Arriving with "/" (or the dashboard's search button) puts the cursor in the search box.
  useEffect(() => {
    if ((location.state as { focusSearch?: boolean } | null)?.focusSearch) searchRef.current?.focus()
  }, [location.state])

  // Debounce typing so we do not send a request on every key press.
  useEffect(() => {
    if (search === q) return
    const t = setTimeout(() => update({ q: search, page: '' }), 250)
    return () => clearTimeout(t)
  }, [search])

  const clients = useAsync(() => clientsApi.search({ q, status, tag, archived, page, size, sort, direction }), [q, status, tag, archived, page, size, sort, direction])
  const tags = useAsync(() => clientsApi.tags(), [])

  function update(changes: Record<string, string>) {
    const next = new URLSearchParams(params)
    Object.entries(changes).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)))
    setParams(next, { replace: true })
  }

  function toggleSort(key: SortKey) {
    // Dates start newest first; text starts A to Z.
    const firstDirection = key === 'updatedAt' || key === 'createdAt' ? 'desc' : 'asc'
    const nextDirection = sort === key ? (direction === 'asc' ? 'desc' : 'asc') : firstDirection
    update({ sort: key === 'name' && nextDirection === 'asc' ? '' : key, direction: nextDirection === 'asc' ? '' : 'desc', page: '' })
  }

  const openQuickView = (e: MouseEvent, id: number) => {
    // Clicks on links and buttons inside the row keep their own behaviour.
    if ((e.target as HTMLElement).closest('a, button')) return
    setQuickView(id)
  }

  const sortProps = { sort, direction, onSort: toggleSort }
  const [now] = useState(() => Date.now())
  const filtered = Boolean(q || status || tag || archived !== 'false')
  const firstLoad = clients.loading && !clients.data

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Clients</h1>
          <p className="muted small">
            Click a row for a quick view. Press <kbd>/</kbd> to search, <kbd>n</kbd> to add a client.
          </p>
        </div>
        <Link to="/clients/new" className="btn btn-primary">
          <Icon name="plus" size={16} />
          Add client
        </Link>
      </div>

      <div className="toolbar">
        <div className="search-box">
          <Icon name="search" size={17} />
          <input
            id="client-search"
            ref={searchRef}
            type="search"
            aria-label="Search clients by name or company"
            placeholder="Search by name or company"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Escape') {
                setSearch('')
                e.currentTarget.blur()
              }
            }}
          />
          <span className="search-end">
            {search ? (
              <button type="button" className="search-clear" aria-label="Clear search" onClick={() => setSearch('')}>
                <Icon name="close" size={12} />
              </button>
            ) : (
              <kbd aria-hidden="true">/</kbd>
            )}
          </span>
        </div>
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

      <div className="toolbar">
        <div className="segmented" role="group" aria-label="Filter by status">
          <button type="button" aria-pressed={status === ''} onClick={() => update({ status: '', page: '' })}>
            All
          </button>
          {CLIENT_STATUSES.map((s) => (
            <button key={s} type="button" aria-pressed={status === s} onClick={() => update({ status: s, page: '' })}>
              <span className={`dot dot-${s.toLowerCase()}`} aria-hidden="true" />
              {statusLabel(s)}
            </button>
          ))}
        </div>
        {filtered && (
          <button type="button" className="btn btn-small btn-ghost" onClick={() => update({ q: '', status: '', tag: '', archived: '', page: '' })}>
            <Icon name="close" size={14} /> Clear filters
          </button>
        )}
        <span className="muted small" style={{ marginLeft: 'auto' }} aria-live="polite">
          {clients.data && (
            <>
              {clients.data.totalItems} client{clients.data.totalItems === 1 ? '' : 's'}
              {clients.loading ? ' · updating…' : ''}
            </>
          )}
        </span>
      </div>

      <ErrorBanner error={clients.error} onRetry={clients.reload} />

      {clients.data && clients.data.items.length === 0 && (
        <div className="card">
          <EmptyState title={filtered ? 'No clients match your search.' : 'No clients yet.'}>
            {filtered ? (
              <button type="button" className="btn" onClick={() => update({ q: '', status: '', tag: '', archived: '', page: '' })}>
                Clear filters
              </button>
            ) : (
              <Link to="/clients/new" className="btn btn-primary">
                Add your first client
              </Link>
            )}
          </EmptyState>
        </div>
      )}

      {(firstLoad || (clients.data && clients.data.items.length > 0)) && (
        <>
          <div className="table-wrap">
            <table className={`table table-rows-clickable${clients.loading && clients.data ? ' table-busy' : ''}`} aria-busy={clients.loading}>
              <thead>
                <tr>
                  <SortHeader {...sortProps} k="name" label="Name" />
                  <SortHeader {...sortProps} k="company" label="Company" />
                  <th className="hide-sm">Email</th>
                  <th className="hide-sm">Phone</th>
                  <SortHeader {...sortProps} k="status" label="Status" />
                  <th className="hide-sm">Tags</th>
                  <SortHeader {...sortProps} k="updatedAt" label="Updated" className="hide-sm" />
                  <th>
                    <span className="sr-only">Actions</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {firstLoad && <SkeletonRows columns={COLUMNS} />}
                {clients.data?.items.map((c, i) => (
                  <tr key={c.id} className={`row-in${quickView === c.id ? ' row-selected' : ''}`} style={{ animationDelay: `${Math.min(i, 12) * 25}ms` }} onClick={(e) => openQuickView(e, c.id)}>
                    <td>
                      <span className="cell-name">
                        <Avatar name={c.name} />
                        <Link to={`/clients/${c.id}`}>
                          <Highlight text={c.name} query={q} />
                        </Link>
                        {c.archived && <ArchivedBadge />}
                      </span>
                    </td>
                    <td>{c.company ? <Highlight text={c.company} query={q} /> : '—'}</td>
                    <td className="hide-sm">{c.email ?? '—'}</td>
                    <td className="hide-sm nowrap">{c.phone ?? '—'}</td>
                    <td>
                      <StatusBadge status={c.status} />
                    </td>
                    <td className="hide-sm">
                      {c.tags.map((t) => (
                        <button
                          key={t}
                          type="button"
                          className="tag"
                          title={`Show clients tagged ${t}`}
                          onClick={() => update({ tag: t === tag ? '' : t, page: '' })}
                        >
                          {t}
                        </button>
                      ))}
                    </td>
                    <td className="hide-sm" title={formatDateTime(c.updatedAt)}>
                      {now - new Date(c.updatedAt).getTime() < WEEK_MS ? timeAgo(c.updatedAt) : formatDate(c.updatedAt)}
                    </td>
                    <td>
                      <button type="button" className="icon-btn" aria-label={`Quick view ${c.name}`} title="Quick view" onClick={() => setQuickView(c.id)}>
                        <Icon name="eye" size={16} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {clients.data && (
            <div className="list-footer">
              <label className="muted small" style={{ fontWeight: 400, display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                Rows per page
                <select value={size} onChange={(e) => update({ size: e.target.value === '20' ? '' : e.target.value, page: '' })}>
                  {PAGE_SIZES.map((n) => (
                    <option key={n} value={n}>
                      {n}
                    </option>
                  ))}
                </select>
              </label>
              <Pagination page={clients.data.page} totalPages={clients.data.totalPages} onChange={(p) => update({ page: String(p) })} />
            </div>
          )}
        </>
      )}

      {quickView !== null && <ClientQuickView clientId={quickView} onClose={() => setQuickView(null)} onChanged={clients.reload} />}
    </section>
  )
}
