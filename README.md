# Client Manager: multi-tenant client management

A secure web app where many independent firms each manage their own clients, team, notes and audit history. Each firm's data is strictly isolated on the server.

**Stack:** React + TypeScript (frontend) · Java 21, Spring Boot 4.2, Spring Security, Spring Data JPA / Hibernate, Maven (backend) · MySQL 8 (database).

## Features

- **Firm registration.** The first user automatically becomes the firm's Admin.
- **Secure sign-in.** BCrypt passwords, server-side sessions stored in MySQL (HttpOnly cookie), CSRF protection, account lockout, and sign-out of other devices.
- **Multi-tenancy.** Every query is limited to the signed-in user's firm, enforced in four layers (see [docs/MULTI_TENANCY.md](docs/MULTI_TENANCY.md)).
- **Roles.** Admins manage users and invitations and read the audit log. Members work with clients and notes.
- **Email invitations.** Tokens are single-use, hashed and expire.
- **Clients.** Full CRUD with name, company, email, phone, address, notes, tags and status. You can search by name or company and filter by status or tag.
- **Dated notes.** Each note shows its author and a server timestamp, so the whole team shares the client's history.
- **Audit log.** Client create, update and delete are recorded with who, what, which record and when. The log is append-only and Admin-only.
- **Responsive UI.** Works on desktop and mobile, with loading, error and success states.

## Repository layout

```
backend/     Spring Boot API (also serves the built React app in production)
frontend/    React + TypeScript app (Vite)
e2e/         Optional browser run-through of the 8 acceptance tests
docs/        Architecture, API, security, multi-tenancy, testing, deployment
Dockerfile   Production image (frontend + backend in one container)
docker-compose.yml   Local MySQL for development
.do/app.yaml DigitalOcean App Platform spec (Sydney)
.github/workflows/ci.yml   Build + full test suite on every push
```

## Run locally

Requirements: Java 21, Maven 3.9+, Node 22+, Docker (for MySQL and the tests).

```bash
# 1. Database
docker compose up -d mysql

# 2. Backend on http://localhost:8080 (creates tables automatically with Flyway)
cd backend
mvn spring-boot:run

# 3. Frontend on http://localhost:5173 (forwards /api to the backend)
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173 and create a firm. In development, invitation emails are not sent. The Team page shows the invitation link instead, and the backend log prints it.

## Tests

```bash
cd backend && mvn verify     # 32 integration tests on a real MySQL (Testcontainers)
cd frontend && npm run build # strict TypeScript check + production build
```

See [docs/TESTING.md](docs/TESTING.md) for what each test covers and how each of the 8 acceptance tests is verified.

## Build for production

```bash
docker build -t client-app .
docker run -p 8080:8080 --env-file .env client-app
```

Or build without Docker: run `npm run build` in `frontend/`, then `mvn package` in `backend/`. The React build is packed into `backend/target/backend-1.0.0.jar`.

All configuration comes from environment variables. Copy `.env.example` to `.env` and fill it in. **Never commit `.env`.**

Deployment to an Australian region with HTTPS and daily database backups is covered in [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).

## Documentation

| Document | Contents |
|---|---|
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Components, ER diagram, constraints, deletion strategy, roles, decisions |
| [docs/API.md](docs/API.md) | Every endpoint, request/response shapes, status codes |
| [docs/SECURITY.md](docs/SECURITY.md) | Authentication, password hashing, sessions, CSRF, headers |
| [docs/MULTI_TENANCY.md](docs/MULTI_TENANCY.md) | How firm data is isolated, and how that is tested |
| [docs/TESTING.md](docs/TESTING.md) | Test suites, results, manual acceptance checklist |
| [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) | Hosting (Sydney), HTTPS, backups, environment variables, security checklist |
| [docs/FILES.md](docs/FILES.md) | Record of every file created |

## Out of scope

Billing, subscriptions, TOTP, SSO, device fingerprinting, location tracking, push notifications, public APIs, offline write queues and native mobile apps are intentionally not included.
