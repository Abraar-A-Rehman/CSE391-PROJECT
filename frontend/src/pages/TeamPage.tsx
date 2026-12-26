import { useState, type FormEvent } from 'react'
import { clientsApi, invitationsApi, usersApi } from '../api/endpoints'
import { Link } from 'react-router'
import { INVITE_ROLES, ROLES, type Role } from '../api/types'
import { useCurrentUser } from '../auth/AuthContext'
import { ConfirmButton } from '../components/ConfirmButton'
import { ErrorBanner, Spinner, SuccessBanner } from '../components/Feedback'
import { Avatar } from '../components/Avatar'
import { CopyButton } from '../components/CopyButton'
import { Field } from '../components/Field'
import { useToast } from '../components/Toast'
import { useAsync, useMutation } from '../hooks/useAsync'
import { formatDate, formatDateTime, roleLabel } from '../utils/format'

/** Admin only: firm users and invitations. */
export function TeamPage() {
  const me = useCurrentUser()
  const toast = useToast()
  const users = useAsync(() => usersApi.list(), [])
  const invitations = useAsync(() => invitationsApi.list(), [])
  const [email, setEmail] = useState('')
  const [role, setRole] = useState<Role>('MEMBER')
  const [clientId, setClientId] = useState('')
  const [clientMissing, setClientMissing] = useState(false)
  // Only needed for the Client role: the firm's clients that are not archived.
  const invitingClient = role === 'CLIENT'
  const clients = useAsync(() => (invitingClient ? clientsApi.allActive() : Promise.resolve(null)), [invitingClient])
  const [success, setSuccess] = useState<string | null>(null)
  const [devLink, setDevLink] = useState<string | null>(null)

  const invite = useMutation(invitationsApi.create)
  const revoke = useMutation(async (id: number) => {
    await invitationsApi.revoke(id)
    return true
  })
  const changeRole = useMutation(usersApi.changeRole)
  const changeStatus = useMutation(usersApi.changeStatus)
  const inviteErrors = invite.error?.fieldMap ?? {}
  const userError = changeRole.error ?? changeStatus.error

  const submitInvite = async (e: FormEvent) => {
    e.preventDefault()
    setSuccess(null)
    setDevLink(null)
    if (invitingClient && !clientId) {
      setClientMissing(true)
      return
    }
    const result = await invite.run(email, role, invitingClient ? Number(clientId) : null)
    if (result) {
      setSuccess(result.emailSent ? `Invitation sent to ${result.invitation.email}.` : `Invitation created for ${result.invitation.email}.`)
      setDevLink(result.acceptUrl)
      toast.success(`Invitation created for ${result.invitation.email}.`)
      setEmail('')
      setClientId('')
      invitations.reload()
    }
  }

  return (
    <section>
      <h1>Team</h1>

      <div className="card">
        <h2>Invite someone</h2>
        <form className="inline-form" onSubmit={submitInvite} noValidate>
          <Field label="Email" htmlFor="invite-email" error={inviteErrors.email}>
            <input id="invite-email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
          </Field>
          <Field label="Role" htmlFor="invite-role">
            <select
              id="invite-role"
              value={role}
              onChange={(e) => {
                const chosen = INVITE_ROLES.find((r) => r === e.target.value)
                if (chosen) setRole(chosen)
                setClientMissing(false)
              }}
            >
              {INVITE_ROLES.map((r) => (
                <option key={r} value={r}>
                  {roleLabel(r)}
                </option>
              ))}
            </select>
          </Field>
          {invitingClient && (
            <div className="inline-form-row">
              <Field
                label="Which client is this login for?"
                htmlFor="invite-client"
                error={clientMissing ? 'Choose a client first.' : undefined}
                hint="They sign in to the client portal. They see only this client's cases and the updates you mark as visible to the client."
              >
                <select
                  id="invite-client"
                  required
                  value={clientId}
                  disabled={clients.loading}
                  onChange={(e) => {
                    setClientId(e.target.value)
                    setClientMissing(false)
                  }}
                >
                  <option value="">{clients.loading ? 'Loading clients…' : 'Choose a client…'}</option>
                  {(clients.data ?? []).map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.name}
                      {c.company ? ` (${c.company})` : ''}
                    </option>
                  ))}
                </select>
              </Field>
              {clients.data?.length === 0 && (
                <p className="muted small">
                  You have no clients yet. <Link to="/clients/new">Add the client</Link> first, then invite them here.
                </p>
              )}
              <ErrorBanner error={clients.error} onRetry={clients.reload} />
            </div>
          )}
          <button type="submit" className="btn btn-primary" disabled={invite.pending}>
            {invite.pending ? 'Sending…' : 'Send invitation'}
          </button>
        </form>
        <ErrorBanner error={invite.error} />
        <SuccessBanner message={success} />
        {devLink && (
          <div className="alert alert-info">
            Email is not configured on this server (development mode). Share this link manually:{' '}
            <span className="copy-row">
              <code className="break">{devLink}</code>
              <CopyButton value={devLink} label="invitation link" />
            </span>
          </div>
        )}
      </div>

      <div className="card">
        <h2>Pending invitations</h2>
        <ErrorBanner error={invitations.error ?? revoke.error} onRetry={invitations.reload} />
        {invitations.loading && !invitations.data && <Spinner />}
        {invitations.data && invitations.data.length === 0 && <p className="muted">No pending invitations.</p>}
        {invitations.data && invitations.data.length > 0 && (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Email</th>
                  <th>Role</th>
                  <th className="hide-sm">Invited by</th>
                  <th>Expires</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {invitations.data.map((i) => (
                  <tr key={i.id}>
                    <td>{i.email}</td>
                    <td>
                      {roleLabel(i.role)}
                      {i.clientId && (
                        <>
                          {' · '}
                          <Link to={`/clients/${i.clientId}`}>view client</Link>
                        </>
                      )}
                    </td>
                    <td className="hide-sm">{i.invitedBy}</td>
                    <td>{formatDateTime(i.expiresAt)}</td>
                    <td>
                      <ConfirmButton
                        label="Revoke"
                        className="btn btn-small"
                        confirmLabel={`Revoke the invitation for ${i.email}?`}
                        description="The link in their email will stop working."
                        onConfirm={async () => {
                          if (await revoke.run(i.id)) toast.success('Invitation revoked.')
                          invitations.reload()
                        }}
                      />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="card">
        <h2>Users</h2>
        <ErrorBanner error={users.error ?? userError} onRetry={users.error ? users.reload : undefined} />
        {users.loading && !users.data && <Spinner />}
        {users.data && (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Name</th>
                  <th className="hide-sm">Email</th>
                  <th>Role</th>
                  <th>Status</th>
                  <th className="hide-sm">Joined</th>
                </tr>
              </thead>
              <tbody>
                {users.data.map((u) => {
                  const self = u.id === me.id
                  return (
                    <tr key={u.id}>
                      <td>
                        <span className="cell-name">
                          <Avatar name={u.fullName} />
                          <span>
                            {u.fullName}
                            {self && <span className="muted"> (you)</span>}
                          </span>
                        </span>
                      </td>
                      <td className="hide-sm">{u.email}</td>
                      <td>
                        {u.role === 'CLIENT' ? (
                          <span>
                            {roleLabel(u.role)}
                            {u.clientId && (
                              <>
                                {' · '}
                                <Link to={`/clients/${u.clientId}`}>view client</Link>
                              </>
                            )}
                          </span>
                        ) : (
                        <select
                          aria-label={`Role for ${u.fullName}`}
                          value={u.role}
                          disabled={self || changeRole.pending}
                          onChange={async (e) => {
                            const updated = await changeRole.run(u.id, e.target.value === 'ADMIN' ? 'ADMIN' : 'MEMBER')
                            if (updated) {
                              toast.success(`${u.fullName} is now ${roleLabel(updated.role).toLowerCase()}.`)
                              users.reload()
                            }
                          }}
                        >
                          {ROLES.map((r) => (
                            <option key={r} value={r}>
                              {roleLabel(r)}
                            </option>
                          ))}
                        </select>
                        )}
                      </td>
                      <td>
                        <button
                          type="button"
                          className="btn btn-small"
                          disabled={self || changeStatus.pending}
                          onClick={async () => {
                            const updated = await changeStatus.run(u.id, !u.enabled)
                            if (updated) {
                              toast.success(`${u.fullName} was ${updated.enabled ? 'enabled' : 'disabled'}.`)
                              users.reload()
                            }
                          }}
                        >
                          {u.enabled ? 'Active · Disable' : 'Disabled · Enable'}
                        </button>
                      </td>
                      <td className="hide-sm">{formatDate(u.createdAt)}</td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
        <p className="muted small">Changing a role or disabling a user signs them out on all devices.</p>
      </div>
    </section>
  )
}
