# Production deployment

> Just need a free demo (course project, portfolio)? See [FREE_HOSTING.md](FREE_HOSTING.md): Render + TiDB Cloud, $0, no credit card.

## What production needs

| Need | How it is met |
|---|---|
| HTTPS | Hosting platform terminates TLS (automatic certificates). App sends HSTS and sets `Secure` cookies. |
| Australian region | DigitalOcean **Sydney (SYD)** for both app and database (recommended), or AWS **Sydney (ap-southeast-2)**. |
| Managed MySQL | DigitalOcean Managed MySQL (or Amazon RDS for MySQL). |
| Daily backups | Built into the managed database (see below). |
| Secrets | Environment variables only (`.env.example` lists them). |
| Client ownership | All accounts are created by and billed to the client. The developer is only invited as a team member. |

## Recommended: DigitalOcean, Sydney

Why: one provider, both the app platform and managed MySQL are available in Sydney, HTTPS is automatic, and database backups are daily with point-in-time recovery. It is also the simplest to hand over.

Verified on 6 Dec 2026 from DigitalOcean's documentation:
- App Platform "Dynamic" apps and Managed MySQL are both listed as available in SYD ([Regional availability](https://docs.digitalocean.com/platform/regional-availability/)).
- Managed MySQL: "Full cluster backups are taken daily and write-ahead-logs are maintained to allow you to restore to any point-in-time within the previous seven days" ([MySQL features](https://docs.digitalocean.com/products/databases/mysql/details/features/)).

Check current prices on DigitalOcean's pricing page before choosing sizes; a 1 GB app instance and the smallest MySQL cluster are enough to start.

### Steps (done by the client, or by the developer inside the client's account)

1. **Git repository (client-owned).** The client creates a private GitHub repository under their own account or organisation, and invites the developer. Push this code to `main`.
2. **DigitalOcean account (client-owned).** Sign up with the client's business email and payment card. Enable two-factor authentication. Invite the developer under *Settings → Team* if needed.
3. **Database.** *Create → Databases → MySQL 8*, region **Sydney (SYD1)**.
   - Create a database `clientapp` and a user `clientapp` (under *Users & Databases*).
   - Under *Settings → Trusted sources*, allow only the App Platform app (after step 4).
   - Copy host, port (usually 25060), user and password.
4. **App.** *Create → App Platform* → connect the GitHub repo → it detects the `Dockerfile`. Region **Sydney**. HTTP port **8080**. Health check path `/actuator/health`. (Or edit `.do/app.yaml` and run `doctl apps create --spec .do/app.yaml`.)
5. **Environment variables** (mark passwords as *Encrypted*):
   ```
   SPRING_PROFILES_ACTIVE=prod
   DB_URL=jdbc:mysql://<host>:25060/clientapp?sslMode=REQUIRED&serverTimezone=UTC
   DB_USERNAME=clientapp
   DB_PASSWORD=<from step 3>
   APP_BASE_URL=https://<your domain>
   MAIL_HOST=<smtp host>   MAIL_PORT=587   MAIL_USERNAME=…   MAIL_PASSWORD=…   MAIL_FROM=no-reply@<your domain>
   ```
6. **Email (SMTP).** Any SMTP provider works (for example Amazon SES, Postmark, Mailgun, SendGrid). Verify the sending domain (SPF/DKIM) so invitations are not marked as spam. The app will not start in `prod` without `MAIL_HOST`.
7. **Domain and HTTPS.** In the app's *Settings → Domains*, add the client's domain (e.g. `clients.firm.com.au`) and create the DNS record shown. App Platform issues and renews the TLS certificate automatically. Set `APP_BASE_URL` to this https URL.
8. **First deploy.** Flyway creates all tables automatically on first start. Open the site and register the first firm.
9. **Run the manual checklist** in [TESTING.md](TESTING.md#3-manual-checklist-for-a-new-deployment).

### Backups

- **Automatic daily backups** with 7-day point-in-time restore are included in DigitalOcean Managed MySQL. Nothing to configure.
- **Restore:** *Databases → your cluster → Backups → Restore from backup* creates a new cluster from a chosen point in time; then point `DB_URL` at it.
- **Test a restore** once after go-live and then every few months.
- **Optional longer retention:** if the firm needs more than 7 days, schedule a nightly `mysqldump` to object storage (e.g. DigitalOcean Spaces in SYD1) from a small scheduled job. This is optional and not part of the app.

## Alternative: AWS, Sydney (ap-southeast-2)

- Database: Amazon RDS for MySQL 8 with automated backups. Retention can be set from 1 to 35 days ([AWS docs](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_WorkingWithAutomatedBackups.BackupRetention.html)). Set 14–35 days and a backup window outside business hours.
- App: the same Docker image on Amazon ECS (Fargate) or Elastic Beanstalk, behind an Application Load Balancer with an ACM certificate for HTTPS.
- More setup than DigitalOcean, but more control and longer backup retention. Melbourne (ap-southeast-4) is also an Australian option.

## Running without Docker (any Linux server)

```bash
cd frontend && npm ci && npm run build && cd ..
cd backend && ./mvnw -B -DskipTests package
# copy backend/target/backend-1.0.0.jar to the server
export SPRING_PROFILES_ACTIVE=prod DB_URL=… DB_USERNAME=… DB_PASSWORD=… APP_BASE_URL=… MAIL_HOST=… MAIL_FROM=…
java -jar backend-1.0.0.jar
```

Put a reverse proxy with TLS (e.g. Caddy or nginx + Let's Encrypt) in front. It must send `X-Forwarded-Proto: https`; the app trusts forwarded headers (`server.forward-headers-strategy=framework`) so it knows the request was HTTPS.

## Production security checklist

- [ ] `SPRING_PROFILES_ACTIVE=prod` (forces `Secure` cookies and requires SMTP).
- [ ] Site reachable only over HTTPS; HTTP redirects to HTTPS (platform setting).
- [ ] Database not publicly reachable (trusted sources / security group = app only), TLS required (`sslMode=REQUIRED`).
- [ ] Database user is a dedicated `clientapp` user, not the admin user.
- [ ] Strong, unique passwords in encrypted environment variables; nothing in Git.
- [ ] `CORS_ALLOWED_ORIGINS` left empty (same-origin deployment).
- [ ] Hosting, database, domain, email and GitHub accounts owned by the client, with 2FA on.
- [ ] Backups visible in the database console; one test restore done.
- [ ] Optional hardening: after the first deploy, revoke `UPDATE, DELETE` on `audit_logs` from the app user and run future Flyway migrations with a separate migration user.

## Configuration reference

| Variable | Required in prod | Default (dev) | Purpose |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | yes (`prod`) | – | Production settings |
| `DB_URL` | yes | `jdbc:mariadb://localhost:3306/clientapp?createDatabaseIfNotExist=true` (XAMPP) | JDBC URL: `jdbc:mysql://…` for MySQL 8, `jdbc:mariadb://…` for MariaDB |
| `DB_USERNAME`, `DB_PASSWORD` | yes | `root` / empty (XAMPP) | DB credentials |
| `APP_BASE_URL` | yes | `http://localhost:5173` | Used in invitation links |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | yes | none (links logged) | SMTP |
| `PORT` | no | 8080 | HTTP port |
| `SESSION_TIMEOUT` | no | `7d` | Idle session timeout and cookie lifetime |
| `COOKIE_SECURE` | no | `false` (forced `true` in prod) | Secure cookie flag |
| `MAX_FAILED_LOGINS` / `LOCKOUT_DURATION` | no | `5` / `15m` | Login lockout |
| `INVITATION_VALIDITY` | no | `72h` | Invitation expiry |
| `CORS_ALLOWED_ORIGINS` | no | empty | Only if the frontend is on another origin |
