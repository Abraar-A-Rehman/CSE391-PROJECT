# Client Manager: multi-tenant client management

A secure web app where many independent firms each manage their own clients, team, notes and audit history. Each firm's data is strictly isolated on the server.

**Stack:** React + TypeScript (frontend) · Java 21, Spring Boot 4.2, Spring Security, Spring Data JPA / Hibernate, Maven (backend) · MySQL (database; XAMPP's MariaDB locally, MySQL 8 in production).

**Project video (8 min 42 s):** [watch or download the walkthrough](docs/video/Client-Manager-project-video.mp4) · [captions](docs/video/Client-Manager-captions.srt) · [script](docs/video/Client-Manager-video-script.docx)

## Features

- **Firm registration.** The first user automatically becomes the firm's Admin.
- **Secure sign-in.** BCrypt passwords, server-side sessions stored in MySQL (HttpOnly cookie), CSRF protection, account lockout, and sign-out of other devices.
- **Multi-tenancy.** Every query is limited to the signed-in user's firm, enforced in four layers (see [docs/MULTI_TENANCY.md](docs/MULTI_TENANCY.md)).
- **Roles.** Admins manage users, invitations and case types and read the audit log. Members work with clients, notes and cases. Client-portal logins only see their own cases.
- **Email invitations.** Tokens are single-use, hashed and expire.
- **Clients.** Full CRUD with name, company, email, phone, address, notes, tags and status. You can search by name or company and filter by status or tag.
- **Dated notes.** Each note shows its author and a server timestamp, so the whole team shares the client's history.
- **Cases.** Each case belongs to one client, has a firm-defined case type, and gets a unique readable id such as `CASE-2026-0001`. Cases move through four stages (Open → In progress → Awaiting client → Completed) with a progress bar.
- **Case history.** Every case keeps an append-only timeline: opened, stage changes, assignment, edits, notes, archive and restore, each with who and when.
- **Client portal.** Staff can invite a client's contact, from the Team page (role **Client**) or from the client's page. The contact signs in and sees only that client's cases, their progress, and the updates staff chose to share. Internal notes stay private.
- **Archive instead of delete.** Clients and cases can be archived and restored. Archived records are hidden from the default lists (see the Archived filter) and kept read-only. Archiving a client archives its open cases too.
- **Audit log.** Client and case changes are recorded with who, what, which record and when. The log is append-only and Admin-only.
- **Dashboard.** The home page shows live numbers for your firm: clients by status (donut chart), new clients per week (bar chart), recently updated clients, the latest notes and popular tags. Everything is clickable and opens the matching filtered list.
- **Interactive UI.** Click a client row for a slide-in quick view (change status or add a note without leaving the list). Sort by clicking column headers, search highlights matches as you type, and tags are clickable filters. Actions confirm with toast notifications, and deletes ask in a dialog.
- **Dark mode and shortcuts.** Switch light/dark with the moon/sun button (remembered in the browser). Keyboard shortcuts: `/` search, `n` new client, `g` then `d` dashboard, `g` then `c` clients, `t` theme, `?` list of shortcuts.
- **Responsive UI.** Works on desktop and mobile, with skeleton loaders, error and success states, and smooth transitions (turned off if your OS asks for reduced motion).

## Folder structure

The frontend, backend and database are kept in separate top-level folders.

```
CSE391-PROJECT/
├── frontend/            React + TypeScript app (Vite)
│   └── src/
│       ├── api/         typed API client (fetch, CSRF, errors)
│       ├── auth/        signed-in user + route guards
│       ├── components/  reusable UI pieces
│       ├── hooks/       loading / error state helpers
│       ├── pages/       one file per screen
│       └── utils/
├── backend/             Spring Boot API (Java 21, Maven)
│   ├── mvnw, mvnw.cmd   Maven wrapper (no Maven install needed)
│   └── src/main/java/com/clientapp/
│       ├── config/  controller/  dto/  entity/  exception/
│       ├── repository/  security/  service/  validation/
│   └── src/test/java/   integration tests
├── database/            MySQL / MariaDB
│   ├── migrations/      V1, V2, V3 ... applied automatically by the backend (Flyway)
│   ├── schema.sql       whole schema in one file, for phpMyAdmin import
│   ├── seed.sql         optional demo data
│   └── README.md
├── docs/                architecture, API, security, multi-tenancy, testing, deployment
├── e2e/                 optional browser run-through of the 8 acceptance tests
├── Dockerfile, docker-compose.yml, .do/app.yaml, render.yaml, .github/workflows/ci.yml
└── .env.example         list of settings (environment variables)
```

## Run locally with XAMPP (Windows)

### What you need to install once

| Tool | Why | Check it works |
|---|---|---|
| [XAMPP](https://www.apachefriends.org/) | MySQL (MariaDB) database and phpMyAdmin | XAMPP Control Panel opens |
| [Java 21 JDK](https://adoptium.net/) (Temurin 21) | Runs the backend | `java -version` shows 21 |
| [Node.js 22 LTS](https://nodejs.org/) | Builds and runs the frontend | `node -v` shows v22 or newer |

Maven is **not** needed: the backend folder includes the Maven wrapper (`mvnw.cmd`), which downloads Maven on first use.

### Step 1: Start the database

1. Open the **XAMPP Control Panel** and click **Start** next to **MySQL**. Apache is only needed if you want phpMyAdmin.
2. Choose **one** of these:
   - **Automatic (easiest):** do nothing more. The backend creates the `clientapp` database and all tables when it starts.
   - **phpMyAdmin:** start Apache too, open http://localhost/phpmyadmin, go to **Import**, choose `database/schema.sql` and click **Go**. You can also import `database/seed.sql` for demo data. All demo logins use the password `Password123` (see **Demo logins** below).

The backend's defaults match a fresh XAMPP install (`localhost:3306`, user `root`, empty password), so no settings are needed. If your MySQL `root` user has a password, set it first in the same terminal as Step 2:

```powershell
$env:DB_PASSWORD="your-password"     # PowerShell (the VS Code default terminal)
set DB_PASSWORD=your-password        # Command Prompt (cmd)
```

### Step 2: Start the backend (terminal 1)

```bat
cd backend
.\mvnw.cmd spring-boot:run
```

The `.\` at the start is needed in PowerShell. Wait for `Started ClientAppApplication`. The API is now on http://localhost:8080. The first run takes a few minutes while it downloads dependencies.

### Step 3: Start the frontend (terminal 2)

```bat
cd frontend
npm.cmd install
npm.cmd run dev
```

Use `npm.cmd` (not `npm`) in PowerShell, because Windows often blocks the `npm` script there.

Start the backend first and wait until it is ready. If you sign in too early you see a 502 error: wait a few seconds and try again.

Open **http://localhost:5173**. Create a firm or sign in with a demo login.

In local development, invitation emails are not sent. When you invite someone on the **Team** page (staff or client) or from a client's page (client portal), the invitation link appears on the screen instead, and it is also printed in the backend terminal.

### Demo logins (after importing `database/seed.sql`)

All use the password `Password123`.

| Login | Role | What to try |
|---|---|---|
| `admin@harbour.test` | Admin, Harbour Accounting | Case types, Team, Audit log |
| `member@harbour.test` | Member, Harbour Accounting | Clients, Cases, case history, archive |
| `client@harbour.test` | Client portal for John Smith | Only John Smith's cases and progress |
| `admin@bondi.test` | Admin, Bondi Legal | A second firm: sees none of Harbour's data |
| `client@bondi.test` | Client portal for Sarah Brown | |
| `admin@ishtique.test` | Admin, Ishtique Legals | A third firm, a law firm with its own clients and cases |
| `member@ishtique.test` | Member, Ishtique Legals | |
| `client@ishtique.test` | Client portal for Rafi Chowdhury | Only Rafi Chowdhury's cases and progress |

**Already ran the app before this update?** The backend upgrades your database automatically on the next start (migration V3). The new demo data needs an empty database: in phpMyAdmin drop the `clientapp` database, start the backend once, stop it, then import `database/seed.sql`.

### Common problems

| Problem | Fix |
|---|---|
| `Access denied for user 'root'` | Your MySQL root user has a password: `set DB_PASSWORD=...` before `.\mvnw.cmd spring-boot:run`. |
| `Communications link failure` | MySQL is not started in XAMPP, or it uses another port. Set `DB_URL=jdbc:mariadb://localhost:3307/clientapp?createDatabaseIfNotExist=true` with your port. |
| Port 8080 already in use | XAMPP's Tomcat or another program uses 8080. Stop it, or `set PORT=8081` and change the port in `frontend/vite.config.ts`. |
| `npm.ps1 cannot be loaded because running scripts is disabled` | Type `npm.cmd` instead of `npm`. |
| `mvnw.cmd` is not recognised (PowerShell) | Type `.\mvnw.cmd`, and make sure you are inside the `backend` folder. |
| 502 error when signing in | The backend is not ready yet. Wait for `Started ClientAppApplication` in terminal 1. |
| `java` is not recognised | Install Java 21 and reopen the terminal. |

### macOS / Linux

The steps are the same. Use `./mvnw spring-boot:run` instead of `mvnw.cmd`, and `export DB_PASSWORD=...` instead of `set`. Without XAMPP, `docker compose up -d mysql` starts a MariaDB with the same defaults.

## Tests

```bash
cd backend && .\mvnw.cmd verify  # 50 integration tests on a real database (needs Docker Desktop)
cd frontend && npm run build     # strict TypeScript check + production build
```

The tests run on MySQL 8.4 and MariaDB (10.11 and 10.4, as shipped by XAMPP). See [docs/TESTING.md](docs/TESTING.md) for what each test covers and how each of the 8 acceptance tests is verified.

## Build for production

```bash
docker build -t client-app .
docker run -p 8080:8080 --env-file .env client-app
```

Without Docker, run `npm run build` in `frontend/`, then `mvnw.cmd package` in `backend/`. The React build and the database migrations are packed into `backend/target/backend-1.0.0.jar`. Then run `java -jar backend/target/backend-1.0.0.jar` and open http://localhost:8080.

All configuration comes from environment variables. Copy `.env.example` to `.env` and fill it in. **Never commit `.env`.**

Deployment to an Australian region with HTTPS and daily database backups is covered in [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md). For a **free** demo deployment (Render + TiDB Cloud), follow [docs/FREE_HOSTING.md](docs/FREE_HOSTING.md).

## Documentation

| Document | Contents |
|---|---|
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Components, ER diagram, constraints, deletion strategy, roles, decisions |
| [docs/API.md](docs/API.md) | Every endpoint, request/response shapes, status codes |
| [docs/SECURITY.md](docs/SECURITY.md) | Authentication, password hashing, sessions, CSRF, headers |
| [docs/MULTI_TENANCY.md](docs/MULTI_TENANCY.md) | How firm data is isolated, and how that is tested |
| [docs/TESTING.md](docs/TESTING.md) | Test suites, results, manual acceptance checklist |
| [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) | Hosting (Sydney), HTTPS, backups, environment variables, security checklist |
| [docs/FREE_HOSTING.md](docs/FREE_HOSTING.md) | Free demo hosting: Render + TiDB Cloud, step by step (with Bangla notes) |
| [database/README.md](database/README.md) | Tables, schema files, demo data, how to change the schema |
| [docs/FILES.md](docs/FILES.md) | Record of every file created |

## Out of scope

Billing, subscriptions, TOTP, SSO, device fingerprinting, location tracking, push notifications, public APIs, offline write queues and native mobile apps are intentionally not included.
