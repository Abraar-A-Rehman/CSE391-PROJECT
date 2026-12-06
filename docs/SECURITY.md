# Authentication and password security

## Passwords

- Hashed with **BCrypt, cost factor 12** (`BCryptPasswordEncoder(12)`). BCrypt is slow on purpose and adds a random salt per password, so leaked hashes are very expensive to crack.
- Plain-text passwords are never stored or logged. The hash lives only in `users.password_hash`; no DTO contains it (tested in `AuthenticationTest.passwordHashIsNeverReturnedByTheApi`).
- Policy (`@StrongPassword`): 10 to 72 characters, at least one letter and one number. 72 bytes is BCrypt's input limit; longer input is rejected rather than silently truncated.

> **বাংলা:** BCrypt পাসওয়ার্ডকে এমনভাবে "হ্যাশ" করে যাতে উল্টো করে আসল পাসওয়ার্ড বের করা প্রায় অসম্ভব। প্রতিটি পাসওয়ার্ডে আলাদা "salt" যোগ হয়, তাই একই পাসওয়ার্ডের হ্যাশও আলাদা দেখায়।

## Sessions (how login stays persistent)

- Login creates a **server-side session**, stored in MySQL by Spring Session JDBC. The browser only holds a random session id in the `CLIENTAPP_SESSION` cookie.
- Cookie flags: `HttpOnly` (JavaScript cannot read it), `Secure` (HTTPS only; forced on in the `prod` profile), `SameSite=Lax`, max age = `SESSION_TIMEOUT` (default 7 days).
- Sessions survive server restarts and work across several server instances because they are in the database.
- Each device has its own session. On the **Account** page a user sees their signed-in devices and can sign them out one by one or all at once.
- The session id changes at login (protection against session fixation).
- When an admin changes a user's role or disables them, all that user's sessions are deleted at once.
- Expired or missing session: every `/api/**` call returns `401` JSON; the React app shows the login page with "Your session has expired" and returns the user to the page they were on.

Why not JWT in localStorage? Any XSS bug could steal a token from localStorage, and a JWT stays valid until it expires even after logout. Server sessions avoid both problems.

## Login protection

- Error messages never reveal whether an email is registered ("Invalid email or password.").
- After `MAX_FAILED_LOGINS` failures (default 5) the account is locked for `LOCKOUT_DURATION` (default 15 minutes); the API returns `429`.
- Spring Security's `DaoAuthenticationProvider` also hashes a dummy password for unknown emails, so response time does not reveal which emails exist.

## CSRF (cross-site request forgery)

Because the session is a cookie, the app uses Spring Security's SPA CSRF protection. The server sets a readable `XSRF-TOKEN` cookie; the React app sends its value in the `X-XSRF-TOKEN` header on every POST/PUT/PATCH/DELETE. A malicious site cannot read that cookie, so it cannot forge the header. Requests without it get `403` (tested in `AuthenticationTest.stateChangingRequestsRequireCsrfToken`).

## Authorization

- Every `/api/**` endpoint except register, login, CSRF and the two public invitation endpoints requires a session.
- Admin endpoints are protected by URL rules **and** `@PreAuthorize` on the services/controllers.
- Tenant isolation is described in [MULTI_TENANCY.md](MULTI_TENANCY.md).

## Invitations

- Token: 32 bytes from `SecureRandom` (256 bits), Base64URL-encoded.
- Only the **SHA-256 hash** of the token is stored. A database leak does not reveal usable links.
- Single use, expires after `INVITATION_VALIDITY` (default 72 hours), revocable by an admin. Re-inviting the same email revokes the older invitation.
- The invited email cannot be changed by the invitee; the role comes from the invitation, not from the request.

## Other protections

| Threat | Protection |
|---|---|
| SQL injection | JPA/JPQL with bound parameters only; LIKE wildcards in search are escaped. |
| XSS | React escapes all output; strict Content-Security-Policy (`script-src 'self'`). |
| Clickjacking | `X-Frame-Options: DENY`, CSP `frame-ancestors 'none'`. |
| MIME sniffing | `X-Content-Type-Options: nosniff`. |
| Downgrade to HTTP | HSTS (1 year) on HTTPS responses. |
| Information leakage | Errors use Problem Details JSON; stack traces and SQL are never returned. |
| Mass assignment | Request DTOs contain only editable fields; server sets ids, firm, author, timestamps. |
| Lost updates between devices | Optimistic locking (`version`) on clients; stale writes get `409`. |
| Open redirect after login | The `next` parameter must be a same-site path. |
| CORS abuse | CORS closed by default (same-origin deployment). Enable only listed origins via `CORS_ALLOWED_ORIGINS`. |

## Secrets

No secrets are in the code. Database, SMTP and URL settings come from environment variables (see `.env.example`). The `prod` profile has no defaults for them, so the app will not start with missing configuration.
