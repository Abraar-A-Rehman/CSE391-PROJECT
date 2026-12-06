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
├── controller   Auth, Client (incl. notes), User, Invitation, AuditLog
├── service      AuthService, LoginAttemptService, SessionLoginService, ClientService,
│                NoteService, UserService, InvitationService, AuditService, MailService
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
├── components   Layout, Field, Feedback (spinner, banners), TagInput, ConfirmButton, Pagination
├── pages        Login, Register, AcceptInvite, Clients, ClientDetail, ClientForm, Team, AuditLog, Account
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
        varchar role "ADMIN or MEMBER"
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

The exact DDL is in `database/migrations/V1__initial_schema.sql`, and the Spring Session tables are in `V2__spring_session.sql`. `database/schema.sql` combines both for a one-click phpMyAdmin import. See [database/README.md](../database/README.md).

### Keys, constraints and indexes

- `users.email` is unique across the whole system. One email means one login in one firm, so login never needs a "choose your firm" step.
- `users`, `clients`: `UNIQUE (id, firm_id)`. Child tables reference the pair `(id, firm_id)`.
- Composite foreign keys enforce "same firm" in MySQL itself:
  - `client_notes (client_id, firm_id) → clients (id, firm_id)` with `ON DELETE CASCADE`
  - `client_notes (author_id, firm_id) → users (id, firm_id)`
  - `clients (created_by, firm_id) → users (id, firm_id)`
  - `invitations (invited_by, firm_id) → users (id, firm_id)`
  - `audit_logs (actor_user_id, firm_id) → users (id, firm_id)`
- `CHECK` constraints on `role` and `status` values.
- Indexes: `clients (firm_id, name)`, `(firm_id, company)`, `(firm_id, status)`, `(firm_id, updated_at)`; `client_notes (firm_id, client_id, created_at)`; `audit_logs (firm_id, created_at)` and `(firm_id, entity_type, entity_id)`; `invitations (firm_id, email)`; `client_tags (tag)`.

### Deletion strategy

| Entity | Strategy | Why |
|---|---|---|
| Client | Hard delete. Notes and tags are removed by `ON DELETE CASCADE`. | The spec requires delete. The audit row keeps the client id and name, so history survives. |
| Audit log | Never updated or deleted by the app. | The entity is `@Immutable`, the repository has no update/delete methods, and there are no endpoints. There is no FK to `clients`, so audit rows outlive the client. |
| User | Deactivate (`enabled = false`), never delete. | Notes and audit entries keep a valid author. |
| Invitation | Marked accepted or revoked. Expired ones older than 30 days are purged daily. | Keeps the table small. |
| Firm | Not deletable in this version. | Out of scope. |

## Roles and permissions

| Action | ADMIN | MEMBER |
|---|---|---|
| View, search, filter clients | ✅ | ✅ |
| Create, edit, delete clients | ✅ | ✅ |
| Add and view client notes | ✅ | ✅ |
| Delete a note | any note | own notes only |
| List users, change role, enable/disable | ✅ (not themselves; the last active admin cannot be removed) | ❌ |
| Invite users, list and revoke invitations | ✅ | ❌ |
| View audit log | ✅ | ❌ |
| Change or delete audit records | ❌ nobody | ❌ |

Enforced on the server twice: URL rules in `SecurityConfig` (`/api/users/**`, `/api/audit-logs/**` need ADMIN) and `@PreAuthorize("hasRole('ADMIN')")` on the services and controller. The frontend only hides links for convenience.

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
