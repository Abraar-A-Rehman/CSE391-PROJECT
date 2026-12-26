# Start here: fresh setup on Windows (XAMPP)

You need three programs: **XAMPP**, **Java 21 (JDK)** and **Node.js 22**. Links are in `README.md`.

## 1. Database

1. Open the XAMPP Control Panel. Start **MySQL** and **Apache**.
2. Open http://localhost/phpmyadmin.
3. If you see an old `clientapp` database, open it, then **Operations → Drop the database**. This deletes everything saved in the old app.
4. On the phpMyAdmin home page, click **Import**, choose `database/schema.sql`, and click **Import** (or **Go**). This creates the empty tables.
5. Click **Import** again, choose `database/seed.sql`, and run it. This adds the demo logins.

## 2. Backend (terminal 1)

Open a terminal in this folder (the one that holds `backend`, `frontend` and `database`):

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Wait until you see `Started ClientAppApplication`. The first run downloads files, so it is slower. Keep this terminal open.

## 3. Frontend (terminal 2)

Open a second terminal in the same folder:

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

Keep this terminal open too. Open http://localhost:5173.

## 4. Sign in

There is one sign-in page for everyone. The app opens the right screen for each login. The password for all of them is `Password123`.

| Login | Who | What opens |
|---|---|---|
| `admin@harbour.test` | Admin | Dashboard, clients, cases, team, audit log |
| `member@harbour.test` | Member (staff) | Dashboard, clients, cases |
| `client@harbour.test` | **Client** (John Smith) | Client portal: only this client's cases |
| `admin@bondi.test` | Admin of a second firm | Only Bondi's data |
| `client@bondi.test` | **Client** (Sarah Brown) | Client portal: only this client's cases |
| `admin@ishtique.test` | Admin of Ishtique Legals | Dashboard, clients, cases, team, audit log |
| `member@ishtique.test` | Member (staff) of Ishtique Legals | Dashboard, clients, cases |
| `client@ishtique.test` | **Client** (Rafi Chowdhury) | Client portal: only this client's cases |

Already set up with older demo data? Import only `database/seed-ishtique-legals.sql` to add Ishtique Legals. It keeps your existing data.

## 5. Invite a client from the Team page

1. Sign in as an admin, for example `admin@ishtique.test`. Open **Team**.
2. Type the client's email. In **Role**, choose **Client**.
3. A second box appears. Choose which client record this login is for.
4. Click **Send invitation**. No email is sent on your own computer, so the link is shown on the screen. Copy it.
5. Open the link in a private (incognito) window. Enter a name and a password.
6. The client portal opens. It shows only that client's cases and the updates staff marked as visible to the client.

## If something goes wrong

- **502 error when signing in:** the backend is still starting. Wait for `Started ClientAppApplication`.
- **`npm` "running scripts is disabled":** type `npm.cmd`, not `npm`.
- **`mvnw.cmd` is not recognised:** type `.\mvnw.cmd`, and check that you are inside `backend`.
- **Seed import says "Duplicate entry":** the old data is still there. Repeat step 1 from number 3.

More help: the "Common problems" table in `README.md`.
