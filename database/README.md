# Database (MySQL / MariaDB)

Everything about the database lives in this folder.

| File | What it is |
|---|---|
| `migrations/V1__initial_schema.sql` | Tables, keys, constraints and indexes for the app. |
| `migrations/V2__spring_session.sql` | Tables that store login sessions (Spring Session). |
| `migrations/V3__cases_history_archiving_portal.sql` | Cases, case types, case history, case-id counters, archiving, client-portal logins. |
| `schema.sql` | V1 + V2 + V3 in one file, with `CREATE DATABASE`. Import it in phpMyAdmin. |
| `seed.sql` | Optional demo data: 3 firms, 5 staff + 3 client-portal logins, 19 clients (2 archived), 12 case types, 13 cases (3 archived) with history, notes and audit rows. Needs an empty database. |
| `seed-ishtique-legals.sql` | Only the Ishtique Legals demo firm. Import once to add it to an existing database without losing data. Not needed after the current `seed.sql`, which already includes it. |
| `er-diagram.png` | Picture of the original tables (V1) and how they connect. The diagram in `docs/ARCHITECTURE.md` also shows the V3 tables. |

The backend runs the files in `migrations/` automatically (with Flyway) the first time it starts, so importing `schema.sql` is optional. Use whichever way you prefer:

- **Automatic:** start XAMPP MySQL, then start the backend. It creates the `clientapp` database and all tables.
- **Manual (phpMyAdmin):** import `schema.sql`, then optionally `seed.sql`, then start the backend. The backend sees the tables, records them as version 3, and does not recreate them.

**Upgrading an existing database:** if the backend has run before, just start the new version: Flyway applies V3 on top of your data. To load the new demo data, drop the `clientapp` database, start the backend once (or import `schema.sql`), then import `seed.sql`.

Demo logins from `seed.sql` all use the password `Password123`: `admin@harbour.test`, `member@harbour.test`, `admin@bondi.test`, `admin@ishtique.test`, `member@ishtique.test` (staff) and `client@harbour.test`, `client@bondi.test`, `client@ishtique.test` (client portal).

## Tables

| Table | Purpose |
|---|---|
| `firms` | One row per firm (tenant). |
| `users` | People who log in. Each user belongs to exactly one firm and has the role ADMIN, MEMBER or CLIENT. A CLIENT (portal) login has `client_id` set to the one client it may see. Passwords are BCrypt hashes. |
| `invitations` | Pending, accepted or revoked invitations. Only a SHA-256 hash of the token is stored. Client-portal invitations carry `client_id`. |
| `clients` | A firm's clients. `archived_at` is set when the client is archived. |
| `case_types` | The firm's list of case types (e.g. Tax return). Inactive types stay on old cases. |
| `cases` | A firm's cases. Each belongs to one client and one case type, and has a unique `reference` within the firm (e.g. `CASE-2026-0001`), a stage (`status`), optional assignee and due date, and `archived_at`. |
| `case_reference_counters` | The last case number used per firm and year, used to hand out the next `reference` safely. |
| `case_events` | Append-only case history: who did what and when. `visible_to_client` decides what the client portal shows. |
| `client_tags` | Tags on a client (one row per tag). |
| `client_notes` | Dated notes on a client, with their author. |
| `audit_logs` | Append-only history of client and case actions (create, update, delete, archive, restore). |
| `SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES` | Login sessions, so you stay signed in across restarts and devices. |
| `flyway_schema_history` | Created by the backend; records which migrations have been applied. |

Every firm-owned table has a `firm_id` column. Composite foreign keys such as `(client_id, firm_id) → clients(id, firm_id)` mean the database itself refuses to link one firm's data to another firm. See `docs/MULTI_TENANCY.md`.

## Changing the schema

1. Add a new file `migrations/V4__short_description.sql`. Never edit V1, V2 or V3 after they have been applied anywhere.
2. Update the JPA entities in `backend/src/main/java/com/clientapp/entity/`.
3. Append the new SQL to `schema.sql` so the one-file import stays complete, and raise `spring.flyway.baseline-version` in `backend/src/main/resources/application.yml` to the new version (it tells the backend which version an imported `schema.sql` already contains).
4. Avoid column names that are reserved words in MySQL 8 (for example `last_value`, `rank`, `groups`): MariaDB may accept them while MySQL does not.

Compatibility: tested with MariaDB 10.11 (current XAMPP), MariaDB 10.4 (older XAMPP) and MySQL 8.4.
