# REST API

Base path `/api`. JSON in and out. Authentication uses the session cookie set by login/registration.

**CSRF:** every `POST`, `PUT`, `PATCH` and `DELETE` must send the header `X-XSRF-TOKEN` with the value of the `XSRF-TOKEN` cookie. Call `GET /api/auth/csrf` once to receive the cookie.

## Errors

Every error uses RFC 9457 Problem Details:

```json
{
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "errors": [{ "field": "email", "message": "must be a well-formed email address" }]
}
```

| Status | Meaning |
|---|---|
| 400 | Validation failed (see `errors`) or bad request |
| 401 | Not signed in, session expired, or wrong email/password |
| 403 | Signed in but not allowed (e.g. member on admin endpoint, client-portal login on a staff endpoint), or missing CSRF token |
| 404 | Not found, **or belongs to another firm** |
| 405 | Method not supported (e.g. trying to modify audit logs) |
| 409 | Conflict: email already registered, stale `version`, last admin, changing an archived record, deleting a client that has cases |
| 410 | Invitation expired |
| 429 | Too many failed logins (account temporarily locked) |
| 500 | Unexpected server error (details are logged, never returned) |

## Paged lists

```json
{ "items": [ ... ], "page": 0, "size": 20, "totalItems": 57, "totalPages": 3 }
```

## Authentication

| Method | Path | Access | Body | Response |
|---|---|---|---|---|
| GET | `/api/auth/csrf` | public | – | 204, sets `XSRF-TOKEN` cookie |
| POST | `/api/auth/register-firm` | public | `{firmName, fullName, email, password}` | 201 `Me`; creates firm + ADMIN and signs in |
| POST | `/api/auth/login` | public | `{email, password}` | 200 `Me`; sets session cookie |
| POST | `/api/auth/logout` | any | – | 204 |
| GET | `/api/auth/me` | signed in | – | 200 `Me` |
| GET | `/api/auth/sessions` | signed in | – | 200 `SessionInfo[]` (own devices) |
| DELETE | `/api/auth/sessions/{id}` | signed in | – | 204; signs out that device |
| POST | `/api/auth/sessions/revoke-others` | signed in | – | 204; signs out all other devices |

`Me`: `{ id, email, fullName, role: "ADMIN"|"MEMBER"|"CLIENT", firm: { id, name }, client: { id, name } | null }`. `client` is only set for client-portal logins.

## Who can call what

| Role | Can reach |
|---|---|
| ADMIN | everything below |
| MEMBER | clients, notes, cases, case history, reading case types, client-portal invitations |
| CLIENT (client portal) | only `/api/auth/**` (own session) and `/api/portal/**`. Every other endpoint returns 403. |

`SessionInfo`: `{ id, createdAt, lastAccessedAt, userAgent, current }`. The `id` is a hash, not the real session id.

Password rule: 10–72 characters with at least one letter and one number.

## Users (ADMIN only)

| Method | Path | Body | Response |
|---|---|---|---|
| GET | `/api/users` | – | `User[]` of the caller's firm |
| PATCH | `/api/users/{id}/role` | `{role}` | `User`; ends that user's sessions |
| PATCH | `/api/users/{id}/status` | `{enabled}` | `User`; disabling ends their sessions |

`User`: `{ id, email, fullName, role, enabled, createdAt, clientId }`. `clientId` is only set for CLIENT logins. Admins cannot change themselves, and the last active admin cannot be demoted or disabled (409). A CLIENT login cannot be changed to a staff role or back (400); it can be disabled.

## Invitations

| Method | Path | Access | Body | Response |
|---|---|---|---|---|
| GET | `/api/invitations` | ADMIN | – | pending `Invitation[]` |
| POST | `/api/invitations` | ADMIN | `{email, role, clientId?}`; `CLIENT` needs `clientId` (400 without it, 404 if it is not a client of this firm, 409 if archived); `ADMIN` / `MEMBER` must not send it (400) | 201 `{invitation, emailSent, acceptUrl}` |
| DELETE | `/api/invitations/{id}` | ADMIN | – | 204 (revoke) |
| GET | `/api/invitations/preview?token=…` | public | – | `{firmName, email, role, expiresAt}`; 404 invalid/used, 410 expired |
| POST | `/api/invitations/accept` | public | `{token, fullName, password}` | 201 `Me`; creates the user and signs in |

`acceptUrl` is only returned when SMTP is not configured (development). In production it is `null` and the link is only in the email.

Client-portal invitations can also be created from the client's page: `POST /api/clients/{id}/portal-invitations` (below), which Members can use too. Both ways use the same preview and accept endpoints; accepting creates a CLIENT login linked to that client.

## Clients

| Method | Path | Body | Response |
|---|---|---|---|
| GET | `/api/clients?q=&status=&tag=&archived=false&page=0&size=20&sort=name&direction=asc` | – | `Page<Client>` |
| GET | `/api/clients/tags` | – | `string[]` tags used in the firm |
| POST | `/api/clients` | `ClientRequest` | 201 `Client` |
| GET | `/api/clients/{id}` | – | `Client` |
| PUT | `/api/clients/{id}` | `ClientRequest` incl. `version` | `Client`; 409 if `version` is stale |
| DELETE | `/api/clients/{id}` | – | 204; 409 if the client has cases or portal logins (archive it instead) |
| POST | `/api/clients/{id}/archive` | – | `Client`; also archives its open cases; 409 if already archived |
| POST | `/api/clients/{id}/restore` | – | `Client`; also restores the cases archived with it; 409 if not archived |
| GET | `/api/clients/{id}/portal-users` | – | `PortalUser[]`: `{ id, email, fullName, enabled, createdAt }` |
| POST | `/api/clients/{id}/portal-invitations` | `{email}` | 201 `{invitation, emailSent, acceptUrl}`; ADMIN or MEMBER; 409 if the client is archived |

- `q` matches **name or company**, case-insensitive, "contains". Max 100 characters.
- `archived`: `false` (default) = active clients, `true` = archived only, `all` = both.
- An archived client is read-only: `PUT`, new notes and new cases return 409 until it is restored.
- `status`: `LEAD`, `ACTIVE`, `INACTIVE`. `tag`: exact tag. `sort`: `name`, `company`, `status`, `createdAt`, `updatedAt`. `size`: 1–100.

`ClientRequest`:

```json
{
  "name": "Jane Citizen",          // required, max 150
  "company": "Citizen Holdings",   // max 150
  "email": "jane@example.com",     // valid email, max 254
  "phone": "+61 2 9000 0000",      // digits, spaces, + ( ) - .  max 40
  "address": "1 George St, Sydney",// max 500
  "notes": "General information",  // max 10,000
  "tags": ["vip", "tax"],          // max 20; each 1-40 letters/numbers/space/-/_ ; stored lower-case
  "status": "ACTIVE",              // required
  "version": 3                     // required on PUT only
}
```

`Client` = the fields above plus `id`, `createdBy` (name), `version`, `createdAt`, `updatedAt`, `archived`, `archivedAt`.

## Client notes

| Method | Path | Body | Response |
|---|---|---|---|
| GET | `/api/clients/{id}/notes` | – | `Note[]`, newest first |
| POST | `/api/clients/{id}/notes` | `{body}` (1–5,000 chars) | 201 `Note` |
| DELETE | `/api/clients/{id}/notes/{noteId}` | – | 204; author or ADMIN only (else 403) |

`Note`: `{ id, clientId, body, authorId, authorName, createdAt }`. Author and time are always set by the server; any `authorId`/`createdAt` in the request is ignored.

## Dashboard

| Method | Path | Body | Response |
|---|---|---|---|
| GET | `/api/dashboard` | – | `DashboardSummary` (ADMIN, MEMBER) |

`DashboardSummary`: `{ totalClients, byStatus: {LEAD, ACTIVE, INACTIVE}, newClientsLast30Days, notesLast30Days, newClientsByWeek: [{weekStart, count}] (8 weeks, Monday-based, UTC, oldest first), topTags: [{tag, count}] (up to 8), recentClients: [{id, name, company, status, updatedAt}] (5 most recently updated), recentNotes: [{id, clientId, clientName, authorName, excerpt, createdAt}] (5 newest, excerpt up to 140 chars) }`. Every number and row comes from the caller's own firm only. Archived clients and their notes are left out.

## Case types

| Method | Path | Access | Body | Response |
|---|---|---|---|---|
| GET | `/api/case-types` | ADMIN, MEMBER | – | `CaseType[]` (active and inactive) |
| POST | `/api/case-types` | ADMIN | `{name, description, active?}` | 201 `CaseType`; 409 if the name exists (case-insensitive) |
| PUT | `/api/case-types/{id}` | ADMIN | `{name, description, active?}` | `CaseType` |
| DELETE | `/api/case-types/{id}` | ADMIN | – | 204; 409 if any case uses it (make it inactive instead) |

`CaseType`: `{ id, name, description, active }`. Inactive types stay on old cases but cannot be chosen for new ones (400).

## Cases (ADMIN and MEMBER)

| Method | Path | Body | Response |
|---|---|---|---|
| GET | `/api/cases?q=&status=&typeId=&clientId=&archived=false&page=0&size=20&sort=updatedAt&direction=desc` | – | `Page<Case>` |
| GET | `/api/cases/assignees` | – | `{id, fullName}[]`: active staff who can be assigned |
| POST | `/api/cases` | `{clientId, caseTypeId, title, description?, status?, assignedToId?, dueDate?}` | 201 `Case` |
| GET | `/api/cases/{id}` | – | `Case` |
| PUT | `/api/cases/{id}` | `{caseTypeId, title, description, status, assignedToId, dueDate, version}` | `Case`; 409 if `version` is stale |
| POST | `/api/cases/{id}/status` | `{status}` | `Case` (quick stage change) |
| GET | `/api/cases/{id}/history` | – | `CaseEvent[]`, newest first |
| POST | `/api/cases/{id}/notes` | `{body, visibleToClient?}` | 201 `CaseEvent` (a note on the timeline; internal by default) |
| POST | `/api/cases/{id}/archive` | – | `Case` |
| POST | `/api/cases/{id}/restore` | – | `Case`; 409 if its client is archived |

- There is no `DELETE`: cases are archived so their history is kept.
- `q` matches the case reference, title or client name. `status`: `OPEN`, `IN_PROGRESS`, `AWAITING_CLIENT`, `COMPLETED`. `archived`: as for clients. `sort`: `reference`, `title`, `status`, `dueDate`, `createdAt`, `updatedAt`.
- `clientId`, `caseTypeId` and `assignedToId` from another firm give 404. `assignedToId` must be an active ADMIN or MEMBER (else 400). The client of a case cannot be changed.
- An archived case is read-only (409) until restored.
- `dueDate` is a date: `"2026-06-30"`.

`Case`: `{ id, reference, title, description, status, statusLabel, progress, caseType: {id, name}, client: {id, name}, assignedTo: {id, name} | null, dueDate, archived, archivedAt, createdBy, version, createdAt, updatedAt }`

- `reference` is the human-readable unique id, `CASE-<year>-<number>` (e.g. `CASE-2026-0001`). It is unique within the firm, made by the server, and never changes. Any `reference` in the request is ignored.
- `progress` is derived from `status`: Open 25, In progress 50, Awaiting client 75, Completed 100.

`CaseEvent`: `{ id, type, actorName, details, visibleToClient, createdAt }`. `type`: `CREATED`, `UPDATED`, `STATUS_CHANGED`, `ASSIGNED`, `NOTE`, `ARCHIVED`, `RESTORED`. There are no endpoints to change or delete history entries.

## Client portal (CLIENT only, read-only)

| Method | Path | Response |
|---|---|---|
| GET | `/api/portal/cases` | `PortalCase[]`: the signed-in client's non-archived cases |
| GET | `/api/portal/cases/{id}` | `{ caseInfo: PortalCase, history: PortalEvent[] }`; 404 for another client's or an archived case |

`PortalCase`: `{ id, reference, title, description, caseType, status, statusLabel, progress, contactName, dueDate, createdAt, updatedAt }`

`PortalEvent`: `{ id, type, actorName, details, createdAt }`. Only history entries with `visibleToClient = true` are returned (case opened, stage changes, and notes staff chose to share). Internal notes, assignments, edits and archive entries are never sent.

## Audit logs (ADMIN only, read-only)

| Method | Path | Response |
|---|---|---|
| GET | `/api/audit-logs?action=&entityType=&entityId=&from=&to=&page=0&size=50` | `Page<AuditLog>` newest first |

`action`: `CLIENT_CREATED`, `CLIENT_UPDATED`, `CLIENT_DELETED`, `CLIENT_ARCHIVED`, `CLIENT_RESTORED`, `CASE_CREATED`, `CASE_UPDATED`, `CASE_ARCHIVED`, `CASE_RESTORED`. `entityType`: `CLIENT` or `CASE`. `from`/`to`: ISO-8601 instants.

`AuditLog`: `{ id, actorUserId, actorName, actorEmail, action, entityType, entityId, entityLabel, changes, createdAt }`. `changes` is a JSON string of changed fields for updates, e.g. `{"company":{"from":"Old Co","to":"New Co"}}`.

There are no endpoints to create, change or delete audit records.

## Health

`GET /actuator/health` → `{"status":"UP"}` (public, no details).

## Example with curl

```bash
B=https://clients.example.com.au
curl -c jar -b jar $B/api/auth/csrf
X=$(grep XSRF-TOKEN jar | awk '{print $7}')
curl -c jar -b jar -H "X-XSRF-TOKEN: $X" -H 'Content-Type: application/json' \
     -d '{"email":"alice@firm.com","password":"…"}' $B/api/auth/login
curl -b jar "$B/api/clients?q=smith"
```
