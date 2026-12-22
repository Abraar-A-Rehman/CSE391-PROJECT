# Architecture

## Overview

```
Browser (React + TypeScript SPA)
   │  HTTPS, same origin, JSON
   │  Cookie: CLIENTAPP_SESSION (HttpOnly) + XSRF-TOKEN (CSRF)
   ▼
Spring Boot 4.2 (Java 21)
   ├─ Spring Security ─ session auth, CSRF, role checks, security headers
   ├─ TenantContextFilter ─ copies the signed-in user's firm id for this request
   ├─ Controllers ─► Services ─► Spring Data JPA repositories (Hibernate 7)
   │                               └─ @TenantId filter adds `firm_id = ?` automatically
   └─ Spring Session JDBC ─ sessions stored in MySQL
   ▼
MySQL 8 / MariaDB (XAMPP) (Flyway migrations, InnoDB, utf8mb4)
```

In production the React build is packaged inside the Spring Boot JAR and served from the same origin. That means no CORS is needed and cookies stay first-party.

| Layer | Technology |
|---|---|
| Frontend | React 19, TypeScript (strict), React Router, Vite (build tool) |
| Backend | Java 21, Spring Boot 4.2, Spring Security 7, Spring Data JPA / Hibernate 7, Maven |
| Sessions | Spring Session JDBC (MySQL) |
| Database | MySQL 8 or MariaDB 10.4+ (XAMPP), Flyway migrations from `database/migrations/` |
| Email | Spring Mail (any SMTP provider) |
| Tests | JUnit 5, Testcontainers (real MySQL), Playwright (browser run-through) |

## Backend package layout

```
com.clientapp
├── config       AppProperties (typed app.* settings), SPA route forwarding
├── security     SecurityConfig, AppUserPrincipal, CurrentUser, TenantContext(+Filter),
│                TenantIdentifierResolver, SessionService, JSON 401/403 handlers
├── controller   Auth, Client (incl. notes, archive, portal invitations), Case, CaseType,
│                Portal (client portal), User, Invitation, AuditLog
├── service      AuthService, LoginAttemptService, SessionLoginService, ClientService,
│                NoteService, CaseService, CaseTypeService, CaseReferenceGenerator,
│                PortalService, UserService, InvitationService, AuditService, MailService
├── repository   Spring Data repositories (tenant-scoped methods)
├── entity       JPA entities; TenantOwnedEntity base class with @TenantId
├── dto          Request/response records (entities are never exposed)
├── exception    ApiException hierarchy, GlobalExceptionHandler (RFC 9457 Problem Details)
└── validation   @StrongPassword, @ValidTags
```

## Frontend layout

```
frontend/src
├── api          http.ts (fetch wrapper, CSRF, ApiError), endpoints.ts, types.ts (mirror DTOs)
├── auth         AuthContext (who is signed in, from /api/auth/me), route guards
├── hooks        useAsync / useMutation (loading, error, success states)
├── components   Layout, PortalLayout, Field, Feedback (spinner, banners), TagInput, ConfirmButton, Pagination
│   └── cases    CaseProgress, CaseStatusBadge, CaseTimeline, ClientCasesPanel
├── pages        Login, Register, AcceptInvite, Clients, ClientDetail, ClientForm, Cases, CaseDetail,
│                CaseForm, CaseTypes, PortalCases, PortalCaseDetail, Team, AuditLog, Account
├── styles       cases.css (styles for the case, archive and portal screens)
└── utils        date and label formatting
```

The backend is the only source of truth. The browser stores nothing in localStorage; it asks `/api/auth/me` on start-up.

## Database schema

```mermaid
erDiagram
    FIRMS ||--o{ USERS : employs
    FIRMS ||--o{ INVITATIONS : issues
    FIRMS ||--o{ CLIENTS : owns
    FIRMS ||--o{ CLIENT_NOTES : owns
    FIRMS ||--o{ AUDIT_LOGS : owns
    USERS ||--o{ INVITATIONS : "invited_by"
    USERS ||--o{ CLIENTS : "created_by"
    USERS ||--o{ CLIENT_NOTES : authors
    USERS ||--o{ AUDIT_LOGS : "actor"
    CLIENTS ||--o{ CLIENT_NOTES : has
    CLIENTS ||--o{ CLIENT_TAGS : tagged
    CLIENTS ||--o{ CASES : has
    CLIENTS |o--o{ USERS : "portal login (client_id)"
    CASE_TYPES ||--o{ CASES : "type of"
    USERS ||--o{ CASES : "assigned_to / created_by"
    CASES ||--o{ CASE_EVENTS : "history"
    FIRMS ||--o{ CASE_TYPES : owns
    FIRMS ||--o{ CASES : owns
    FIRMS ||--o{ CASE_REFERENCE_COUNTERS : numbers

    FIRMS {
        bigint id PK
        varchar name
        datetime created_at
    }
    USERS {
        bigint id PK
        bigint firm_id FK
        varchar email UK
        varchar password_hash "BCrypt"
        varchar full_name
        varchar role "ADMIN, MEMBER or CLIENT"
        bigint client_id FK "CLIENT logins only"
        boolean enabled
        int failed_login_count
        datetime locked_until
        datetime created_at
        datetime updated_at
    }
    INVITATIONS {
        bigint id PK
        bigint firm_id FK
        varchar email
        varchar role
        char token_hash UK "SHA-256"
        bigint invited_by FK
        datetime expires_at
        datetime accepted_at
        datetime revoked_at
        datetime created_at
    }
    CLIENTS {
        bigint id PK
        bigint firm_id FK
        varchar name
        varchar company
        varchar email
        varchar phone
        varchar address
        text notes
        varchar status "LEAD, ACTIVE, INACTIVE"
        bigint created_by FK
        bigint version "optimistic lock"
        datetime created_at
        datetime updated_at
        datetime archived_at "null = active"
    }
    CASE_TYPES {
        bigint id PK
        bigint firm_id FK
        varchar name "unique per firm"
        varchar description
        boolean active
    }
    CASES {
        bigint id PK
        bigint firm_id FK
        varchar reference "CASE-2026-0001, unique per firm"
        bigint client_id FK
        bigint case_type_id FK
        varchar title
        text description
        varchar status "OPEN, IN_PROGRESS, AWAITING_CLIENT, COMPLETED"
        bigint assigned_to FK
        date due_date
        datetime archived_at
        boolean archived_with_client
        bigint created_by FK
        bigint version "optimistic lock"
    }
    CASE_EVENTS {
        bigint id PK
        bigint firm_id FK
        bigint case_id FK
        bigint actor_user_id FK
        varchar actor_name "snapshot"
        varchar event_type
        text details
        boolean visible_to_client
        datetime created_at
    }
    CASE_REFERENCE_COUNTERS {
        bigint firm_id PK
        int ref_year PK
        int last_number
    }
    CLIENT_TAGS {
        bigint client_id PK
        varchar tag PK
    }
    CLIENT_NOTES {
        bigint id PK
        bigint firm_id FK
        bigint client_id FK
        bigint author_id FK
        text body
        datetime created_at
    }
    AUDIT_LOGS {
        bigint id PK
        bigint firm_id FK
        bigint actor_user_id FK
        varchar actor_name "snapshot"
        varchar actor_email "snapshot"
        varchar action
        varchar entity_type
        bigint entity_id
        varchar entity_label "snapshot"
        text changes "JSON field diff"
        datetime created_at
    }
```

The exact DDL is in `database/migrations/V1__initial_schema.sql`, the Spring Session tables are in `V2__spring_session.sql`, and cases, case types, case history, archiving and client-portal logins are in `V3__cases_history_archiving_portal.sql`. `database/schema.sql` combines all three for a one-click phpMyAdmin import. See [database/README.md](../database/README.md).

### Keys, constraints and indexes

- `users.email` is unique across the whole system. One email means one login in one firm, so login never needs a "choose your firm" step.
- `users`, `clients`: `UNIQUE (id, firm_id)`. Child tables reference the pair `(id, firm_id)`.
- Composite foreign keys enforce "same firm" in MySQL itself:
  - `client_notes (client_id, firm_id) → clients (id, firm_id)` with `ON DELETE CASCADE`
  - `client_notes (author_id, firm_id) → users (id, firm_id)`
  - `clients (created_by, firm_id) → users (id, firm_id)`
  - `invitations (invited_by, firm_id) → users (id, firm_id)`
  - `audit_logs (actor_user_id, firm_id) → users (id, firm_id)`
  - `users (client_id, firm_id) → clients (id, firm_id)` and `invitations (client_id, firm_id) → clients (id, firm_id)` (client-portal logins)
  - `cases (client_id, firm_id) → clients`, `cases (case_type_id, firm_id) → case_types`, `cases (assigned_to, firm_id)` and `(created_by, firm_id) → users`
  - `case_events (case_id, firm_id) → cases`, `case_events (actor_user_id, firm_id) → users`
- `cases`: `UNIQUE (firm_id, reference)` so a case id is never reused inside a firm. `case_types`: `UNIQUE (firm_id, name)`.
- `CHECK` constraints on `role` and `status` values, and `ck_users_client_link`: a CLIENT user must have a `client_id`, a staff user must not.
- Indexes: `clients (firm_id, name)`, `(firm_id, company)`, `(firm_id, status)`, `(firm_id, updated_at)`; `client_notes (firm_id, client_id, created_at)`; `audit_logs (firm_id, created_at)` and `(firm_id, entity_type, entity_id)`; `invitations (firm_id, email)`; `client_tags (tag)`.

### Deletion strategy

| Entity | Strategy | Why |
|---|---|---|
| Client | **Archive** (`archived_at`), restore at any time. Archiving also archives the client's open cases (marked `archived_with_client`); restoring brings exactly those back. Hard delete is still possible for a client with no cases and no portal logins (e.g. created by mistake). | Keeps case history and portal logins intact. Archived clients are hidden from the default list and are read-only. |
| Case | **Archive only**, no delete. Archived cases are read-only and hidden from the default list. | A case's history (case_events) must survive. |
| Case history (`case_events`) | Never updated or deleted, like the audit log. | `@Immutable` entity, insert-only repository, no endpoints. |
| Case type | Delete only if unused, otherwise make inactive. | Old cases keep their type. |
| Audit log | Never updated or deleted by the app. | The entity is `@Immutable`, the repository has no update/delete methods, and there are no endpoints. There is no FK to `clients`, so audit rows outlive the client. |
| User | Deactivate (`enabled = false`), never delete. | Notes and audit entries keep a valid author. |
| Invitation | Marked accepted or revoked. Expired ones older than 30 days are purged daily. | Keeps the table small. |
| Firm | Not deletable in this version. | Out of scope. |

## Roles and permissions

| Action | ADMIN | MEMBER | CLIENT (portal) |
|---|---|---|---|
| View, search, filter clients | ✅ | ✅ | ❌ |
| Create, edit, delete, archive, restore clients | ✅ | ✅ | ❌ |
| Open, edit, archive, restore cases; change stage; add case notes | ✅ | ✅ | ❌ |
| View case types | ✅ | ✅ | ❌ |
| Add, edit, deactivate, delete case types | ✅ | ❌ | ❌ |
| Invite a client contact to the client portal | ✅ | ✅ | ❌ |
| See own client's cases, progress and shared updates | – | – | ✅ (read-only) |

| Action (staff only) | ADMIN | MEMBER |
|---|---|---|
| Add and view client notes | ✅ | ✅ |
| Delete a note | any note | own notes only |
| List users, change role, enable/disable | ✅ (not themselves; the last active admin cannot be removed) | ❌ |
| Invite users, list and revoke invitations | ✅ | ❌ |
| View audit log | ✅ | ❌ |
| Change or delete audit records | ❌ nobody | ❌ |

Enforced on the server twice: URL rules in `SecurityConfig` (`/api/users/**`, `/api/audit-logs/**` need ADMIN; `/api/portal/**` needs CLIENT; every other `/api/**` path except `/api/auth/**` needs ADMIN or MEMBER) and `@PreAuthorize` on the services and controllers. The frontend only hides links and redirects for convenience.

### Cases, case history and the client portal

- **One client per case.** `cases.client_id` is required and cannot change after creation.
- **Unique case ids.** Besides the numeric database id, each case gets a reference `CASE-<year>-<number>`, numbered per firm and per year. `CaseReferenceGenerator` keeps one counter row per (firm, year) in `case_reference_counters`; the `UPDATE ... SET last_number = last_number + 1` locks that row until the case is committed, so two people creating cases at once never get the same number. `UNIQUE (firm_id, reference)` is the safety net.
- **Progress.** The stage is one of Open → In progress → Awaiting client → Completed. The percentage (25/50/75/100) is derived from the stage, so staff and clients always see the same value.
- **Case history.** Every change writes a `case_events` row in the same transaction: case opened, stage changes, assignment, other edits (which fields), notes, archive and restore. Each row stores who did it and when. Case changes are also written to the firm-wide audit log (`CASE_*` actions).
- **Client portal.** A CLIENT user is a normal `users` row with `role = 'CLIENT'` and a `client_id`. It is created only through an invitation linked to that client, sent from the Team page (Admins) or from the client's page (Admins and Members). The session principal carries the `client_id`; `PortalService` filters by firm **and** that client id, hides archived cases, and only returns history rows with `visible_to_client = true` (case opened, stage changes, notes that staff tick "Visible to the client"). Internal notes, assignments, field edits and archive entries are never sent to the portal.

## Decisions and assumptions

| Decision | Reason |
|---|---|
| Server-side sessions, not JWT | HttpOnly cookie can't be stolen by XSS; sessions can be revoked at once. See [SECURITY.md](SECURITY.md). |
| Shared schema with `firm_id` | Simple and cheap for many small firms. Isolation is enforced in four layers. See [MULTI_TENANCY.md](MULTI_TENANCY.md). |
| 404 for other firms' records | A 403 would confirm that the record exists. |
| Members may delete clients | The spec says members "create and manage clients". Making delete admin-only is a one-line change in `ClientService.delete`. |
| Client status values LEAD / ACTIVE / INACTIVE | Not specified; easy to extend (enum + CHECK constraint migration). |
| Optimistic locking on client updates | Two devices editing the same client get a clear 409 instead of silently overwriting each other. |
| Session idle timeout 7 days (configurable) | "Persistent sessions" was required; set `SESSION_TIMEOUT` shorter if the firm prefers. |
| Account lockout per account (not per IP) | No extra infrastructure. A reverse proxy / WAF rate limit can be added at the hosting layer. |
| Audit covers client create/update/delete | As specified. The enum and table support more actions later. |
| Archive instead of delete for clients and cases | Requested. History, case references and portal logins stay valid. |
| Client portal as a CLIENT role in the same users table | Reuses login, sessions, lockout, invitations and tenant isolation instead of building a second auth system. The CLIENT role is locked out of every staff URL by one rule in `SecurityConfig`. |
| Case progress as four fixed stages | Simple for clients to read. Adding a stage is an enum value plus a CHECK-constraint migration. |
| Case references restart at 0001 each year | Matches how firms usually number files; the year in the id also tells you its age. |
