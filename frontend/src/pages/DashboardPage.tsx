import { Link } from 'react-router'
import { dashboardApi } from '../api/endpoints'
import { CLIENT_STATUSES, type DashboardSummary } from '../api/types'
import { useCurrentUser } from '../auth/AuthContext'
import { Avatar } from '../components/Avatar'
import { BarChart } from '../components/charts/BarChart'
import { DonutChart } from '../components/charts/DonutChart'
import { CountUp } from '../components/CountUp'
import { EmptyState, ErrorBanner } from '../components/Feedback'
import { Icon, type IconName } from '../components/Icon'
import { Skeleton } from '../components/Skeleton'
import { StatusBadge } from '../components/StatusBadge'
import { useAsync } from '../hooks/useAsync'
import { greeting, statusLabel, timeAgo } from '../utils/format'

const shortDate = new Intl.DateTimeFormat(undefined, { day: 'numeric', month: 'short' })

function StatCard({ label, value, sub, icon, to }: { label: string; value: number; sub: string; icon: IconName; to: string }) {
  return (
    <Link to={to} className="card stat-card">
      <span className="stat-icon">
        <Icon name={icon} />
      </span>
      <div className="stat-label">{label}</div>
      <div className="stat-value">
        <CountUp value={value} />
      </div>
      <div className="stat-sub">{sub}</div>
    </Link>
  )
}

function DashboardSkeleton() {
  return (
    <>
      <div className="stat-grid" aria-hidden="true">
        {[0, 1, 2, 3].map((i) => (
          <div key={i} className="card stat-card">
            <Skeleton width="45%" />
            <Skeleton width="30%" height="2rem" style={{ margin: '0.6rem 0' }} />
            <Skeleton width="60%" />
          </div>
        ))}
      </div>
      <div className="dash-grid" aria-hidden="true">
        <div className="card">
          <Skeleton height="168px" />
        </div>
        <div className="card">
          <Skeleton height="168px" />
        </div>
      </div>
    </>
  )
}

function Content({ data }: { data: DashboardSummary }) {
  const user = useCurrentUser()
  const pct = (n: number) => (data.totalClients ? Math.round((n / data.totalClients) * 100) : 0)
  const weeks = data.newClientsByWeek.map((w, i, all) => {
    const start = new Date(`${w.weekStart}T00:00:00Z`)
    return {
      label: i === all.length - 1 ? 'This wk' : shortDate.format(start),
      detail: `week of ${shortDate.format(start)}`,
      value: w.count,
    }
  })

  return (
    <>
      <div className="stat-grid">
        <StatCard label="Total clients" value={data.totalClients} sub="All statuses" icon="users" to="/clients" />
        <StatCard label="Active" value={data.byStatus.ACTIVE} sub={`${pct(data.byStatus.ACTIVE)}% of clients`} icon="check" to="/clients?status=ACTIVE" />
        <StatCard label="Leads" value={data.byStatus.LEAD} sub={`${pct(data.byStatus.LEAD)}% of clients`} icon="star" to="/clients?status=LEAD" />
        <StatCard label="New (30 days)" value={data.newClientsLast30Days} sub={`${data.notesLast30Days} notes added`} icon="trend" to="/clients?sort=createdAt&direction=desc" />
      </div>

      <div className="dash-grid">
        <div className="card">
          <div className="card-header">
            <h2>Clients by status</h2>
          </div>
          <DonutChart
            centerLabel="clients"
            slices={CLIENT_STATUSES.map((s) => ({
              key: s,
              label: statusLabel(s),
              value: data.byStatus[s],
              color: `var(--series-${s.toLowerCase()})`,
              href: `/clients?status=${s}`,
            }))}
          />
        </div>
        <div className="card">
          <div className="card-header">
            <h2>New clients per week</h2>
            <span className="muted small">Last 8 weeks</span>
          </div>
          <BarChart bars={weeks} ariaLabel="New clients per week, last 8 weeks" />
        </div>
      </div>

      <div className="dash-grid-3">
        <div className="card">
          <div className="card-header">
            <h2>Recently updated</h2>
            <Link to="/clients?sort=updatedAt&direction=desc" className="small">
              View all
            </Link>
          </div>
          {data.recentClients.length === 0 ? (
            <EmptyState title="No clients yet." illustration={false} />
          ) : (
            <ul className="feed">
              {data.recentClients.map((c) => (
                <li key={c.id}>
                  <Avatar name={c.name} />
                  <div className="feed-body">
                    <Link to={`/clients/${c.id}`}>{c.name}</Link>
                    <div className="feed-meta">
                      {c.company ?? 'No company'} · {timeAgo(c.updatedAt)}
                    </div>
                  </div>
                  <StatusBadge status={c.status} />
                </li>
              ))}
            </ul>
          )}
        </div>

        <div className="card">
          <div className="card-header">
            <h2>Latest notes</h2>
          </div>
          {data.recentNotes.length === 0 ? (
            <EmptyState title="No notes yet." illustration={false} />
          ) : (
            <ul className="feed">
              {data.recentNotes.map((n) => (
                <li key={n.id}>
                  <Avatar name={n.authorName} />
                  <div className="feed-body">
                    <div className="feed-meta">
                      <strong style={{ color: 'var(--text)' }}>{n.authorName}</strong> on <Link to={`/clients/${n.clientId}`}>{n.clientName}</Link> ·{' '}
                      <time dateTime={n.createdAt} title={new Date(n.createdAt).toLocaleString()}>
                        {timeAgo(n.createdAt)}
                      </time>
                    </div>
                    <p className="feed-text">{n.excerpt}</p>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>

        <div className="card">
          <div className="card-header">
            <h2>Popular tags</h2>
          </div>
          {data.topTags.length === 0 ? (
            <p className="muted small">Tags you add to clients show up here.</p>
          ) : (
            <div>
              {data.topTags.map((t) => (
                <Link key={t.tag} to={`/clients?tag=${encodeURIComponent(t.tag)}`} className="tag">
                  <Icon name="tag" size={12} />
                  {t.tag} <span className="tag-count">{t.count}</span>
                </Link>
              ))}
            </div>
          )}
          <h2 style={{ marginTop: '1.25rem' }}>Quick actions</h2>
          <div className="quick-actions">
            <Link to="/clients/new" className="btn">
              <Icon name="plus" size={16} /> Add a client <kbd style={{ marginLeft: 'auto' }}>n</kbd>
            </Link>
            <Link to="/clients" state={{ focusSearch: true }} className="btn">
              <Icon name="search" size={16} /> Search clients <kbd style={{ marginLeft: 'auto' }}>/</kbd>
            </Link>
            {user.role === 'ADMIN' && (
              <Link to="/team" className="btn">
                <Icon name="mail" size={16} /> Invite a teammate
              </Link>
            )}
          </div>
        </div>
      </div>
    </>
  )
}

/** Home page: live numbers for the firm, a status chart, weekly trend and recent activity. */
export function DashboardPage() {
  const user = useCurrentUser()
  const summary = useAsync(() => dashboardApi.summary(), [])
  const firstName = user.fullName.split(' ')[0]

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>
            {greeting()}, {firstName}
          </h1>
          <p className="muted">Here is what is happening at {user.firm.name}.</p>
        </div>
        <Link to="/clients/new" className="btn btn-primary">
          <Icon name="plus" size={16} />
          Add client
        </Link>
      </div>
      <ErrorBanner error={summary.error} onRetry={summary.reload} />
      {summary.data ? <Content data={summary.data} /> : !summary.error && <DashboardSkeleton />}
    </section>
  )
}
