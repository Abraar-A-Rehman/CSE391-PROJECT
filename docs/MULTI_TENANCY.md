# Multi-tenant isolation

A **tenant** is a firm. All firms share one database and one schema. Every tenant-owned row has a `firm_id` column. The goal is simple: a user of Firm A can never read or change Firm B's clients, notes, cases, case types, case history, users, invitations or audit logs.

> **বাংলা:** সব ফার্মের ডেটা একই ডাটাবেসে থাকে, কিন্তু প্রতিটি সারিতে `firm_id` থাকে। ব্যবহারকারী কোন ফার্মের, সেটা শুধু লগইন সেশন থেকে নেওয়া হয়, ব্রাউজারের পাঠানো ডেটা থেকে কখনো নয়। তাই URL বা request body বদলে অন্য ফার্মের ডেটা দেখা যায় না।

## The four layers

Isolation does not depend on any single mechanism. A bug in one layer is caught by the next.

### 1. The firm comes only from the session

- After login, the server-side session holds an `AppUserPrincipal` with `userId`, `firmId` and `role`.
- No request DTO has a `firmId` field, and no endpoint reads one from the URL or query. If a client sends `firmId`, Jackson ignores it.
- `CurrentUser.firmId()` is the only way services get the firm.

### 2. Hibernate tenant filter (`@TenantId`)

- Every tenant-owned entity extends `TenantOwnedEntity`, whose `firmId` field has Hibernate's `@TenantId`.
- `TenantContextFilter` copies the signed-in user's firm into `TenantContext` (a per-request ThreadLocal), and `TenantIdentifierResolver` gives it to Hibernate.
- Hibernate then adds `where firm_id = ?` to **every** query on those entities, including `findById` and `findAll`, and fills in `firm_id` on insert. It refuses to save an entity whose firm differs from the current one.
- Public endpoints with no signed-in user (register firm, login, invitation preview/accept) and scheduled jobs run as the "system" tenant. They only look records up by globally unique secrets (email, invitation token hash) and set the firm explicitly.

Why a ThreadLocal instead of reading Spring Security directly? Loading the security context reads the session from MySQL, which opens a Hibernate session, which asks for the tenant again: an infinite loop. The filter breaks that loop.

### 3. Explicit firm conditions in every repository call

Services still pass the firm explicitly: `findByIdAndFirmId(id, firmId)`, `search(firmId, …)`, `findAllByFirmIdAndClientId…`. If layer 2 were ever misconfigured, these queries would still filter correctly.

### 4. Database constraints

Composite foreign keys such as `client_notes (client_id, firm_id) → clients (id, firm_id)`, `cases (client_id, firm_id) → clients (id, firm_id)`, `case_events (case_id, firm_id) → cases (id, firm_id)` and `users (client_id, firm_id) → clients (id, firm_id)` make it impossible to store a note that claims Firm A but points at Firm B's client, even with a bug in application code or a manual SQL insert.

## Behaviour on cross-tenant access

| Attempt | Result |
|---|---|
| GET/PUT/DELETE another firm's client | 404 Not Found |
| Read or add notes on another firm's client | 404 |
| Delete another firm's note | 404 |
| Change another firm's user role/status | 404 |
| Revoke another firm's invitation | 404 |
| Read, edit, change stage, add notes to, archive or restore another firm's case | 404 |
| Read case history of another firm's case | 404 |
| Edit or delete another firm's case type | 404 |
| Archive / restore another firm's client, list its portal logins or invite to its portal | 404 |
| Create a case with another firm's `clientId`, `caseTypeId` or `assignedToId` | 404 |
| Search / list / tags / case types / assignees / audit log | only the caller's firm appears |
| Send `firmId` in body or query | ignored; record saved under the caller's firm |

404 is used instead of 403 so that an attacker cannot even learn whether an id exists in another firm.

## The client portal: a second, narrower boundary

A CLIENT (portal) login belongs to a firm like any user, so all four layers above apply. On top of that it is limited to **one client** of that firm:

- The `client_id` comes from the session principal (set at login from `users.client_id`), never from the request.
- `PortalService` queries by firm **and** client id, so another client's case in the same firm returns 404, exactly like another firm's case.
- Only history rows with `visible_to_client = true` are returned; internal notes never leave the server.
- `SecurityConfig` lets the CLIENT role reach only `/api/auth/**` and `/api/portal/**`. Every staff endpoint returns 403.
- The database CHECK `ck_users_client_link` makes sure a CLIENT user always points at a client, and the composite FK makes sure it is a client of the same firm.

## Where this is tested

`backend/src/test/java/com/clientapp/TenantIsolationTest.java` (runs against real MySQL):

1. `test7_firmACannotAccessFirmBRecordsThroughTheApi`: every read and write endpoint, over real HTTP.
2. `tenantIdInRequestBodyOrQueryIsIgnored`: planted `firmId` values are ignored.
3. `hibernateTenantFilterHidesOtherFirmsEvenWithoutExplicitFirmCondition`: plain `findById` / `findAll` return nothing for another firm (and the owning firm does see the record, as a control).
4. `databaseRejectsCrossTenantNoteEvenIfApplicationCodeHadABug`: a raw SQL insert across firms is rejected by MySQL.
5. `firmACannotReadOrChangeFirmBCasesCaseTypesOrHistory`: every case, case-type, archive and portal endpoint, plus Firm B ids used inside Firm A's own requests.
6. `clientPortalLoginOfFirmBCannotSeeFirmACases`: a portal login of one firm gets 404 for another firm's case.
7. `databaseRejectsCrossTenantCasesAndPortalLinks`: raw SQL inserts of a cross-firm case, history row or portal login are rejected.

`ClientPortalTest` covers the client-level boundary (another client's case is 404, internal notes are not returned, the CLIENT role gets 403 on every staff endpoint).

## Rules for future development

- New tenant-owned tables: add `firm_id`, extend `TenantOwnedEntity`, add `UNIQUE (id, firm_id)` if children will reference it, and use composite FKs.
- Never add `firmId` to a request DTO.
- Repository methods for tenant data should take `firmId` explicitly.
- Add a cross-tenant test for every new endpoint.
