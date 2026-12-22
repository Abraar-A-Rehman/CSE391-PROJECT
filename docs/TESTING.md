# Testing

## Summary of results (22 Dec 2026, combined version: dashboard UI + cases + client portal)

| Suite | Count | Result |
|---|---|---|
| Backend integration tests on MySQL 8.4 and MariaDB 10.4 | 50 × 2 | all pass |
| Frontend type check + production build, `npm run lint` | – | pass (warnings only) |

## Earlier results (14 Dec 2026, cases / history / archiving / client portal)

| Suite | Count | Result |
|---|---|---|
| Backend integration tests on MySQL 8.4 and MariaDB 10.4 | 46 × 2 | all pass |
| Frontend type check + production build, `npm run lint` | – | pass (warnings only) |
| phpMyAdmin path on MariaDB 10.4: import new `schema.sql` + `seed.sql`, start backend | – | Flyway baselines at version 3, Hibernate validation passes, demo logins work |
| Upgrade path on MariaDB 10.4: V1 + V2 + old demo data, then V3 | – | migration applies cleanly |
| Browser run-through of cases, history, archive tabs, case types, audit log and client portal (desktop + mobile) | – | works; internal notes not visible in the portal; a client login opening `/clients` is sent to `/portal` |

Screenshots of the new screens are in [`docs/screenshots/cases/`](screenshots/cases/).

## Earlier results (6 Dec 2026)

| Suite | Count | Result |
|---|---|---|
| Backend integration tests (JUnit + Testcontainers) on MySQL 8.4, MariaDB 10.11 and MariaDB 10.4 | 32 × 3 | all pass |
| Interface update (14 Dec 2026): full backend suite incl. new `DashboardTest` on MySQL 8.4; `DashboardTest` also on MariaDB 10.4; browser run-through | 35 + 3 + 8 scenarios | all pass, no console errors |
| Browser run-through of the 8 acceptance tests (Playwright + Chrome) | 8 scenarios + extras | all pass, no console errors |
| Frontend type check + production build (`tsc` strict) | – | pass |
| Production Docker image, `prod` profile against MySQL | – | starts, health UP, Secure/HttpOnly cookie, HSTS |
| phpMyAdmin path: import `database/schema.sql` + `seed.sql` on MariaDB 10.11, then start backend | – | backend adopts the tables, demo logins work, firms isolated |
| Browser run-through on MariaDB 10.11 | 8 scenarios | all pass |

## 1. Backend integration tests

The tests start the **whole application** on a random port against a **real database** in Docker: MySQL 8.4 by default, or MariaDB (what XAMPP ships) with `-Dtest.db=mariadb:10.11`. Each test uses `TestDevice`, a small HTTP client with its own cookie jar, so two `TestDevice`s behave like two browsers. Requests go through real cookies, CSRF tokens and Spring Security, not mocks.

Requirements: Java 21, Maven, Docker running.

```bash
cd backend
./mvnw verify                          # MySQL 8.4
./mvnw verify -Dtest.db=mariadb:10.11  # MariaDB, as in current XAMPP
./mvnw verify -Dtest.db=mariadb:10.4   # MariaDB, as in older XAMPP
```

On Windows use `mvnw.cmd` instead of `./mvnw`.

| Test class | What it proves | Acceptance test |
|---|---|---|
| `AuthenticationTest` | Firm registration creates an ADMIN in the new firm; BCrypt hash stored, never returned; duplicate email 409; validation errors; login/logout; protected endpoints 401; generic login errors; lockout 429; CSRF required; new session id on login; sessions stored in MySQL; list/revoke other devices | **Test 1** |
| `ClientManagementTest` | Create with all fields; persisted; update with optimistic locking (409 on stale); delete; validation; search by name and by company (case-insensitive, wildcards literal); status and tag filters | **Test 2, Test 4** |
| `NotesTest` | Author and timestamp set by server (spoofed values ignored); notes shared in firm, newest first; only author/admin can delete; empty note rejected | **Test 3** |
| `SynchronizationTest` | Admin on device A, same admin on device B and a member on device C see each other's creates, updates, notes and deletes; sessions live in MySQL | **Test 5** |
| `InvitationAndRoleTest` | Invite → preview → accept; only token hash stored; member can use clients; member gets 403 on users, audit, invitations; token single-use; expired 410; revoked 404; role change/disable ends sessions; can't change self | **Test 6** |
| `TenantIsolationTest` | Firm A gets 404 on every read/write of Firm B's clients, notes, users, invitations; lists, search, tags and audit never leak; `firmId` in body/query ignored; Hibernate filter hides other firms even on `findById`; MySQL rejects a cross-firm note | **Test 7 (mandatory)** |
| `DashboardTest` | Dashboard numbers (status counts, new clients, weekly buckets, top tags, recent clients and notes) are correct and count only the caller's firm; members can read it, anonymous users get 401; empty firm gets zeros | – |
| `AuditLogTest` | Delete recorded with user, action, record id/name, timestamp; create/update recorded with field changes; audit can't be modified via API; members can't read audit | **Test 8** |
| `CasesTest` | Admins manage case types, Members only read them (403); duplicate type name 409; a used type can't be deleted, only deactivated; inactive type can't be used; case references `CASE-<year>-0001…` per firm, ignored if sent; 8 parallel creates get 8 different references; case shows its client and can be listed per client; history records opened, assigned, stage changes, edits and notes with actor and time, newest first; progress 25/50/75%; stale `version` 409; history and cases can't be deleted via API; only active staff can be assigned | new |
| `ArchivingTest` | Member archives a client → its open cases are archived and both disappear from default lists but show under `archived=true`; archived client/case is read-only (409); a case can't be restored while its client is archived; restoring the client restores only the cases archived with it; audit has `CLIENT_ARCHIVED` / `CLIENT_RESTORED`; clients with cases or portal logins can't be deleted (409); double archive/restore 409 | new |
| `ClientPortalTest` | A Member invites a client contact; the CLIENT login sees only its own client's non-archived cases with progress; only client-visible history (no internal notes, no `version`, no visibility flags); another client's or archived case 404; CLIENT gets 403 on every staff endpoint and staff get 403 on the portal; an Admin can invite a client from the Team form by choosing the Client role and a client record (missing client 400, other firm's client 404, archived 409, Member 403); CLIENT role can't be given via role change; disabling a portal login ends its session; archived clients can't get portal invitations | new |
| `TenantIsolationTest` (new tests) | Firm A gets 404 on Firm B's cases, history, case types, archive/restore, portal users and portal invitations, and when using Firm B ids inside its own requests; a Firm B portal login can't open Firm A cases; MySQL rejects cross-firm cases, history rows and portal links | **Test 7** |

## 2. Browser acceptance run-through

`e2e/acceptance.mjs` drives Chrome through all 8 scenarios against a running server with an empty database, and saves screenshots.

```bash
# terminal 1: start XAMPP MySQL (or `docker compose up -d mysql`) with no `clientapp` database yet,
# then run the app with the built frontend
cd frontend && npm ci && npm run build && cd ..
cd backend && ./mvnw -DskipTests package && APP_BASE_URL=http://localhost:8080 java -jar target/backend-1.0.0.jar

# terminal 2
cd e2e && npm install
CHROME_PATH="/path/to/chrome" node acceptance.mjs
```

Output from the last run:

```
✓ validation error shown for weak password
✓ TEST 1 firm registered, admin signed in
✓ TEST 2 client created
✓ TEST 3 note added with author/time: Alice Admin | Dec 6, 2026, 1:56 PM
✓ TEST 4 search by name and company works
✓ TEST 5 change on device 2 visible on device 1
✓ TEST 6 member joined, sees clients, blocked from admin pages and API (403)
✓ client invited from the Team page lands in the portal, blocked from staff API (403)
✓ TEST 7 other firm gets 404 for firm 1 client
✓ TEST 8 audit row: … Mia Member mia@harbour.test Deleted client John Smith #1
✓ account page shows 2 signed-in devices
✓ revoked device redirected to login
✓ mobile layout rendered
console errors: []
```

## 3. Manual checklist for a new deployment

Use two different browsers (or one normal + one private window) and a phone.

1. Register a firm → you land on an empty client list as Admin.
2. Add a client with every field → open it, check every field.
3. Add a note → your name and the current time appear.
4. Search by part of a name, then by part of a company.
5. Sign in on the phone → the same client and note are there; add a note on the phone and refresh the desktop.
6. Team → invite a second email → open the email link in the private window → accept → the new member sees clients but no Team / Audit links; opening `/audit` sends them back to Clients.
7. Register a second firm in another browser → its client list is empty; paste the first firm's client URL → "Client not found".
8. Delete a client as the member → as Admin, open Audit log → the deletion shows the member, the client name/id and the time.
9. As Admin, open **Case types** and add a type. Open a client → **New case** → the case gets an id like `CASE-2026-0001` and shows on the client page.
10. On the case page, click **Move to "In progress"**, add one internal note and one note with **Visible to the client** ticked → both appear in the case history with your name and the time.
11. On the **Team** page choose the role **Client** and pick the client (or use the invite box on the client page) → open the link in a private window and accept → the portal shows only this client's cases, the progress bar, and the shared note but not the internal one. Opening `/clients` sends the client back to the portal.
12. Archive the client → it disappears from Clients and its open cases disappear from Cases; both appear under the **Archived** filter/tab; Restore brings them back.

## Continuous integration

`.github/workflows/ci.yml` runs the frontend build and `mvn verify` (including all integration tests with Testcontainers) on every push and pull request.
