import { authApi } from '../api/endpoints'
import { useCurrentUser } from '../auth/AuthContext'
import { ErrorBanner, Spinner } from '../components/Feedback'
import { useAsync, useMutation } from '../hooks/useAsync'
import { deviceLabel, formatDateTime, roleLabel } from '../utils/format'

export function AccountPage() {
  const me = useCurrentUser()
  const sessions = useAsync(() => authApi.sessions(), [])
  const revoke = useMutation(authApi.revokeSession)
  const revokeOthers = useMutation(authApi.revokeOtherSessions)
  const others = (sessions.data ?? []).filter((s) => !s.current).length

  return (
    <section className="narrow">
      <h1>Your account</h1>
      <div className="card">
        <dl className="details">
          <dt>Name</dt>
          <dd>{me.fullName}</dd>
          <dt>Email</dt>
          <dd>{me.email}</dd>
          <dt>Firm</dt>
          <dd>{me.firm.name}</dd>
          <dt>Role</dt>
          <dd>{roleLabel(me.role)}</dd>
        </dl>
      </div>

      <div className="card">
        <div className="page-header">
          <h2>Signed-in devices</h2>
          {others > 0 && (
            <button
              type="button"
              className="btn btn-small"
              disabled={revokeOthers.pending}
              onClick={async () => {
                await revokeOthers.run()
                sessions.reload()
              }}
            >
              Sign out other devices
            </button>
          )}
        </div>
        <ErrorBanner error={sessions.error ?? revoke.error ?? revokeOthers.error} onRetry={sessions.reload} />
        {sessions.loading && !sessions.data && <Spinner />}
        <ul className="session-list">
          {(sessions.data ?? []).map((s) => (
            <li key={s.id}>
              <div>
                <strong>{deviceLabel(s.userAgent)}</strong>
                {s.current && <span className="badge badge-active">This device</span>}
                <div className="muted small">
                  Signed in {formatDateTime(s.createdAt)} · last active {formatDateTime(s.lastAccessedAt)}
                </div>
              </div>
              {!s.current && (
                <button
                  type="button"
                  className="btn btn-small"
                  onClick={async () => {
                    await revoke.run(s.id)
                    sessions.reload()
                  }}
                >
                  Sign out
                </button>
              )}
            </li>
          ))}
        </ul>
      </div>
    </section>
  )
}
