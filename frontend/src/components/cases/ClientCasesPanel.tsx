import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { casesApi, clientsApi } from '../../api/endpoints'
import type { Client } from '../../api/types'
import { EmptyState, ErrorBanner, Spinner, SuccessBanner } from '../Feedback'
import { Field } from '../Field'
import { useAsync, useMutation } from '../../hooks/useAsync'
import { formatDate, formatDay } from '../../utils/format'
import { CaseProgress } from './CaseProgress'
import { ArchivedBadge, CaseStatusBadge } from './CaseStatusBadge'

/**
 * Everything about a client's cases, shown on the client page: the client's cases,
 * client-portal access, and archive / restore. Kept in one component so the client page
 * itself only needs one line to include it.
 */
export function ClientCasesPanel({ client, onClientChanged }: { client: Client; onClientChanged: (c: Client) => void }) {
  const cases = useAsync(() => casesApi.search({ clientId: client.id, archived: 'all', size: 100 }), [client.id, client.archived])
  const portalUsers = useAsync(() => clientsApi.portalUsers(client.id), [client.id])
  const [email, setEmail] = useState('')
  const [inviteLink, setInviteLink] = useState<string | null>(null)
  const [message, setMessage] = useState<string | null>(null)

  const archive = useMutation(() => (client.archived ? clientsApi.restore(client.id) : clientsApi.archive(client.id)))
  const invite = useMutation((address: string) => clientsApi.invitePortalUser(client.id, address))

  const toggleArchive = async () => {
    const updated = await archive.run()
    if (updated) {
      onClientChanged(updated)
      setMessage(updated.archived ? 'Client archived. Its open cases were archived too.' : 'Client restored, with the cases that were archived with it.')
    }
  }

  const submitInvite = async (e: FormEvent) => {
    e.preventDefault()
    const result = await invite.run(email)
    if (result) {
      setEmail('')
      setInviteLink(result.acceptUrl)
      setMessage(result.emailSent ? `Invitation emailed to ${result.invitation.email}.` : `Invitation created for ${result.invitation.email}.`)
    }
  }

  return (
    <>
      <SuccessBanner message={message} />
      {client.archived && (
        <div className="alert alert-info" role="status">
          This client is archived{client.archivedAt ? ` (since ${formatDate(client.archivedAt)})` : ''}. It is read-only and hidden from the
          client list. Restore it to make changes.
        </div>
      )}

      <div className="card">
        <div className="page-header">
          <h2>Cases</h2>
          {!client.archived && (
            <Link to={`/cases/new?clientId=${client.id}`} className="btn btn-primary btn-small">
              New case
            </Link>
          )}
        </div>
        <ErrorBanner error={cases.error} onRetry={cases.reload} />
        {cases.loading && !cases.data && <Spinner label="Loading cases…" />}
        {cases.data && cases.data.items.length === 0 && <EmptyState title="No cases for this client yet." />}
        {cases.data && cases.data.items.length > 0 && (
          <ul className="case-list">
            {cases.data.items.map((k) => (
              <li key={k.id} className={k.archived ? 'is-archived' : ''}>
                <div className="case-list-head">
                  <Link to={`/cases/${k.id}`}>
                    <span className="case-ref">{k.reference}</span> {k.title}
                  </Link>
                  <span>
                    <CaseStatusBadge status={k.status} />
                    {k.archived && <ArchivedBadge />}
                  </span>
                </div>
                <div className="muted small">
                  {k.caseType.name}
                  {k.assignedTo ? ` · ${k.assignedTo.name}` : ''}
                  {k.dueDate ? ` · due ${formatDay(k.dueDate)}` : ''}
                </div>
                <CaseProgress status={k.status} progress={k.progress} compact />
              </li>
            ))}
          </ul>
        )}
      </div>

      <div className="detail-grid">
        <div className="card">
          <h2>Client portal</h2>
          <p className="muted small">
            People with a portal login can sign in and see this client's cases, progress and the history entries you mark as visible to
            the client. Internal notes stay hidden.
          </p>
          <ErrorBanner error={portalUsers.error} onRetry={portalUsers.reload} />
          {portalUsers.data && portalUsers.data.length === 0 && <p className="muted">No portal logins yet.</p>}
          {portalUsers.data && portalUsers.data.length > 0 && (
            <ul className="plain-list">
              {portalUsers.data.map((u) => (
                <li key={u.id}>
                  <strong>{u.fullName}</strong> <span className="muted">{u.email}</span>
                  {!u.enabled && <span className="badge badge-inactive">Disabled</span>}
                </li>
              ))}
            </ul>
          )}
          {!client.archived && (
            <form className="inline-form" onSubmit={submitInvite}>
              <Field label="Invite by email" htmlFor="portal-email" error={invite.error?.fieldMap.email}>
                <input id="portal-email" type="email" required maxLength={254} value={email} onChange={(e) => setEmail(e.target.value)} />
              </Field>
              <button type="submit" className="btn" disabled={invite.pending || !email.trim()}>
                {invite.pending ? 'Inviting…' : 'Send invitation'}
              </button>
            </form>
          )}
          <ErrorBanner error={invite.error?.fieldErrors.length ? null : invite.error} />
          {inviteLink && (
            <p className="small break">
              Email is not set up, so share this one-time link with the client: <code>{inviteLink}</code>
            </p>
          )}
        </div>

        <div className="card">
          <h2>{client.archived ? 'Restore client' : 'Archive client'}</h2>
          <p className="muted small">
            {client.archived
              ? 'Restoring brings the client back to the client list, together with the cases that were archived with it.'
              : 'Archiving hides the client and its open cases from the default lists. Nothing is deleted and the history is kept. You can restore it at any time.'}
          </p>
          <ErrorBanner error={archive.error} />
          <button type="button" className="btn" disabled={archive.pending} onClick={toggleArchive}>
            {archive.pending ? 'Saving…' : client.archived ? 'Restore client' : 'Archive client'}
          </button>
        </div>
      </div>
    </>
  )
}
