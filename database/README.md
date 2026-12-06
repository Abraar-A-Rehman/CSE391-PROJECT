# Database (MySQL / MariaDB)

Everything about the database lives in this folder.

| File | What it is |
|---|---|
| `migrations/V1__initial_schema.sql` | Tables, keys, constraints and indexes for the app. |
| `migrations/V2__spring_session.sql` | Tables that store login sessions (Spring Session). |
| `schema.sql` | V1 + V2 in one file, with `CREATE DATABASE`. Import it in phpMyAdmin. |
| `seed.sql` | Optional demo data: 2 firms, 3 users, 4 clients, notes and audit rows. |
| `er-diagram.png` | Picture of all tables and how they connect (ER diagram). |

The backend runs the files in `migrations/` automatically (with Flyway) the first time it starts, so importing `schema.sql` is optional. Use whichever way you prefer:

- **Automatic:** start XAMPP MySQL, then start the backend. It creates the `clientapp` database and all tables.
- **Manual (phpMyAdmin):** import `schema.sql`, then optionally `seed.sql`, then start the backend. The backend sees the tables, records them as version 2, and does not recreate them.

Demo logins from `seed.sql` all use the password `Password123`: `admin@harbour.test`, `member@harbour.test`, `admin@bondi.test`.

## Tables

| Table | Purpose |
|---|---|
| `firms` | One row per firm (tenant). |
| `users` | People who log in. Each user belongs to exactly one firm and has the role ADMIN or MEMBER. Passwords are BCrypt hashes. |
| `invitations` | Pending, accepted or revoked invitations. Only a SHA-256 hash of the token is stored. |
| `clients` | A firm's clients. |
| `client_tags` | Tags on a client (one row per tag). |
| `client_notes` | Dated notes on a client, with their author. |
| `audit_logs` | Append-only history of client create, update and delete actions. |
| `SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES` | Login sessions, so you stay signed in across restarts and devices. |
| `flyway_schema_history` | Created by the backend; records which migrations have been applied. |

Every firm-owned table has a `firm_id` column. Composite foreign keys such as `(client_id, firm_id) → clients(id, firm_id)` mean the database itself refuses to link one firm's data to another firm. See `docs/MULTI_TENANCY.md`.

## Changing the schema

1. Add a new file `migrations/V3__short_description.sql`. Never edit V1 or V2 after they have been applied anywhere.
2. Update the JPA entities in `backend/src/main/java/com/clientapp/entity/`.
3. Append the new SQL to `schema.sql` so the one-file import stays complete.

Compatibility: tested with MariaDB 10.11 (current XAMPP), MariaDB 10.4 (older XAMPP) and MySQL 8.4.
