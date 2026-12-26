# Free hosting (Render + TiDB Cloud)

This guide puts the whole app online for **$0**. TiDB Cloud needs no card. Render may ask for a card to verify your identity; see Step 3 for how to avoid that. It is good for a course demo or a portfolio. For a real firm's data, use the paid setup in [DEPLOYMENT.md](DEPLOYMENT.md), which has backups and no sleeping.

> **সংক্ষেপে (Bangla):** পুরো অ্যাপটি বিনামূল্যে অনলাইনে চালানোর গাইড। ক্রেডিট কার্ড লাগবে না। ডেমো বা কোর্স প্রজেক্টের জন্য ঠিক আছে, আসল ক্লায়েন্টের ডেটার জন্য নয়।

## How it fits together

| Part | Free service | What it does |
|---|---|---|
| Frontend + backend | **Render** free web service (Docker) | The `Dockerfile` builds the React app *into* the Spring Boot JAR, so one service serves both the pages and the `/api`. |
| Database | **TiDB Cloud Starter** (MySQL-compatible) | Stores firms, users, clients, notes, audit log and login sessions. Flyway creates the tables on first start. |

Why one service instead of putting the frontend on Vercel/Netlify? The app signs users in with a cookie and uses a strict security policy. Keeping pages and API on the **same web address** means no CORS or cross-site cookie setup, which is where most deployment bugs come from.

> **Bangla:** ফ্রন্টএন্ড আর ব্যাকএন্ড একই ঠিকানায় (same domain) চলে, তাই কুকি/CORS নিয়ে কোনো ঝামেলা নেই। ডেটাবেস আলাদা ফ্রি সার্ভিসে (TiDB Cloud) থাকে।

Why TiDB Cloud? Aiven's free MySQL plan has been retired, and Render has no free MySQL. TiDB Cloud Starter speaks the MySQL protocol, and the app's full test suite passes on TiDB (see [Tested](#tested)).

## What the free tiers give you (checked 21 Dec 2026)

These change often. Check the linked pages before relying on them.

- **Render free web service:** 0.1 CPU, 512 MB RAM. It **sleeps after 15 minutes** with no visitors and wakes on the next visit. 750 free instance hours per month, enough for one service running all month. Free services **cannot send email on ports 25, 465 or 587**. Sources: [Render free docs](https://render.com/docs/free), [Blueprint reference](https://render.com/docs/blueprint-spec).
- **TiDB Cloud Starter:** free within the quota, no credit card. Each of your first five instances gets 5 GiB storage and 50 million Request Units per month. TLS is required. Sources: [plans](https://docs.pingcap.com/tidbcloud/select-cluster-tier), [limits](https://docs.pingcap.com/tidbcloud/serverless-limitations/), [TLS](https://docs.pingcap.com/tidbcloud/secure-connections-to-serverless-clusters).

**What this means for you:**
- The first visit after a quiet period takes about **2–3 minutes** while the app wakes up. Open the site a few minutes before a demo.
- **Invitation emails are not sent.** The Team page shows the invitation link instead. Copy it and send it yourself (WhatsApp, Messenger, email).

> **Bangla:** ১৫ মিনিট কেউ না এলে অ্যাপ ঘুমিয়ে যায়; পরের ভিজিটে চালু হতে ২–৩ মিনিট লাগে। ডেমোর আগে একবার সাইটটা খুলে রাখুন। ইনভাইটেশন ইমেইল যাবে না, Team পেজে লিংক দেখাবে, সেটা কপি করে পাঠিয়ে দিন।

## Steps you do yourself (about 15 minutes)

You need: the GitHub account that owns this repository. Everything else is already in the code (`render.yaml`, `application-free.yml`).

### Step 1: Create the free database (TiDB Cloud)

1. Go to <https://tidbcloud.com> and sign up (Google or GitHub sign-in is fine).
2. On **My TiDB**, click **Create Resource** → choose **Starter**.
3. Keep **MySQL Compatible**. Pick **AWS** and the region **Singapore** if it is listed (closest to Render's Singapore region; any region works, just slower).
4. Leave the **spending limit at 0** (this keeps it free). Click **Create**. It takes about 30 seconds.
5. Open the new instance and click **Connect** (top right).
6. Click **Generate Password**. **Copy the password now**: it is shown only once.
7. From the same box, copy the **HOST** (looks like `gateway01.ap-southeast-1.prod.aws.tidbcloud.com`), the **PORT** (`4000`) and the **USERNAME** (looks like `2abcDEF.root`; the part before the dot is part of the name).

You don't need to create tables or a database. The app does that on its first start.

> **Bangla:** TiDB Cloud-এ ফ্রি ডেটাবেস বানান। **Generate Password** চাপার পর পাসওয়ার্ড সাথে সাথে কপি করে রাখুন, পরে আর দেখাবে না। HOST, PORT আর USERNAME কপি করে নিন। টেবিল নিজে বানাতে হবে না।

### Step 2: Build your `DB_URL`

Put your HOST into this line (one line, no spaces):

```
jdbc:mysql://YOUR_HOST:4000/clientapp?sslMode=VERIFY_IDENTITY&createDatabaseIfNotExist=true&serverTimezone=UTC
```

Example: `jdbc:mysql://gateway01.ap-southeast-1.prod.aws.tidbcloud.com:4000/clientapp?sslMode=VERIFY_IDENTITY&createDatabaseIfNotExist=true&serverTimezone=UTC`

- `sslMode=VERIFY_IDENTITY` makes the connection encrypted and checks it really is TiDB Cloud. Java already trusts TiDB Cloud's certificate, so no file is needed.
- `createDatabaseIfNotExist=true` creates the `clientapp` database on first start.

### Step 3: Deploy on Render (manual web service)

Use the manual **Web Service** form, not **Blueprint**. In testing, the Blueprint page asked for a card ("Add credit card to verify your identity"). Others report that the manual form with the **Free** instance type deployed without a card ([example](https://github.com/aakas7125/PLANETARY-SELF-INQUIRY/issues/130)). Render can still ask for a card on any account as a fraud check, so this isn't guaranteed. If it asks, click **Cancel** and see [If Render still asks for a card](#if-render-still-asks-for-a-card).

1. Go to <https://render.com> and sign up **with GitHub**.
2. Click **New** → **Web Service**.
3. Under **Git Provider**, connect GitHub if asked, then pick the repository **cse391-project**.
4. Fill in the form:
   - **Name:** `client-manager` (this becomes part of the web address)
   - **Language** (or **Runtime**): **Docker**
   - **Branch:** `main`
   - **Region:** **Singapore**
   - **Root Directory:** leave empty
   - **Instance Type:** **Free** (make sure it's Free; a paid type will ask for a card)
5. Under **Environment Variables**, click **Add Environment Variable** for each row below. Copy each name exactly.

   | Name | Value |
   |---|---|
   | `SPRING_PROFILES_ACTIVE` | `prod,free` |
   | `JAVA_OPTS` | `-Xmx256m -Xss512k -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=48m -XX:+UseSerialGC -XX:TieredStopAtLevel=1` |
   | `DB_URL` | the line from Step 2 |
   | `DB_USERNAME` | the USERNAME from Step 1 (e.g. `2abcDEF.root`) |
   | `DB_PASSWORD` | the password from Step 1 |

6. Open **Advanced** and set **Health Check Path** to `/actuator/health`. Leave **Dockerfile Path** as `./Dockerfile`. Leave **Auto-Deploy** on.
7. Click **Deploy Web Service**.
8. Wait. The first build takes about **5–10 minutes** (it builds the frontend and the backend). Then the app needs about 2 minutes to start. When the status turns **Live**, click the `https://client-manager-….onrender.com` link at the top.

You don't need to set `APP_BASE_URL` or `PORT`. Render provides both automatically.

> **Bangla:** **Blueprint** নয়, **New → Web Service** ব্যবহার করুন। Language **Docker**, Region **Singapore**, Instance Type অবশ্যই **Free**। উপরের টেবিলের ৫টা Environment Variable হুবহু বসান। Advanced-এ Health Check Path `/actuator/health` দিন। তারপর **Deploy Web Service**। প্রথমবার ১০–১২ মিনিট লাগতে পারে। কার্ড চাইলে **Cancel** চাপুন এবং নিচের বিকল্প অংশ দেখুন।

### If Render still asks for a card

Render can ask any account for a card to "verify your identity" (a $1 hold that is released, not a charge). If you don't want to add one, here are the options I checked on 21 Dec 2026:

- **Azure for Students** (Microsoft): "No credit card required", $100 credit for 12 months, sign up with your university email ([Microsoft](https://azure.microsoft.com/en-us/free/students/)). This can run the same Docker image. The setup has more steps than Render.
- **Not suitable:** Hugging Face Spaces (Docker Spaces now need a paid plan on new accounts), Koyeb ("We require a credit card to prevent fraud and abuse"), Northflank (card required), Back4app Containers (free, but only 256 MB RAM: the app started but became unusably slow at that limit in testing).

> **Bangla:** কার্ড ছাড়া সবচেয়ে ভালো বিকল্প হলো **Azure for Students**। ইউনিভার্সিটির ইমেইল দিয়ে সাইন আপ করলে কার্ড লাগে না, ১২ মাসের জন্য $১০০ ক্রেডিট পাওয়া যায়।

### Step 4: Use it

1. Open the site and click **Create a firm account**. The first user is the firm's Admin.
2. To add a teammate: **Team** → invite by email → copy the link shown → send it to them.
3. Every push to `main` on GitHub redeploys the app automatically.

**Optional demo data:** in TiDB Cloud, open your instance's SQL editor (or connect with any MySQL client using the details from Step 1), paste the contents of `database/seed.sql` and run it. Do this only on an **empty** database (right after the first start, before you register anyone), or it fails with "Duplicate entry". Demo logins then use the password `Password123` (see `database/README.md`).

## Settings reference

With the manual form (Step 3) you type the first five yourself. `render.yaml` holds the same values for anyone who uses a Blueprint instead.

| Variable | Set by | Value |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | you (Step 3) | `prod,free` (production security + free-tier tweaks) |
| `JAVA_OPTS` | you (Step 3) | Memory limits so Java fits in 512 MB, and faster start on 0.1 CPU |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | **you**, in Render | From Steps 1–2. Never commit them to Git. |
| `APP_BASE_URL` | automatic | Taken from Render's `RENDER_EXTERNAL_URL` (used in invitation links). Set it only if you add your own domain. |
| `MAIL_REQUIRED` | `free` profile | `false`: the app runs without SMTP and shows invite links on the Team page. |
| `MAIL_HOST`, `MAIL_PORT`, … | optional | Only if you want real emails later. Render's free plan blocks ports 25/465/587, so you'd need an SMTP provider that offers port **2525**, and `MAIL_PORT=2525`. |
| `DB_POOL_SIZE` | optional | Default `5` database connections. |

What `application-free.yml` changes (only when the `free` profile is on):
- Small database connection pool (5), and connections are recycled every 4.5 minutes, because TiDB Cloud drops connections idle for 340 seconds.
- Invitation link base URL comes from Render automatically.
- Email is optional.

## If something goes wrong

| What you see | Likely cause | Fix |
|---|---|---|
| Render build fails | Usually a temporary download error | Render → service → **Manual Deploy** → **Deploy latest commit**. |
| Logs show `Access denied for user` | Wrong username or password | Username must include the prefix (e.g. `2abcDEF.root`). Generate a new password in TiDB Cloud and update `DB_PASSWORD` in Render → **Environment**. |
| Logs show `Communications link failure` | Wrong host/port in `DB_URL` | Re-copy HOST; port must be `4000`. |
| Site takes minutes to open | The free service was asleep | Normal. Wait 2–3 minutes. |
| Logs show `out of memory` / service restarts | 512 MB limit | Check `JAVA_OPTS` is still set as in `render.yaml`. |

Render logs: open the service → **Logs**.

## Tested

On 21 Dec 2026, in this repository:
- All 32 backend integration tests pass on **TiDB v8.5.4** (`./mvnw test -Dtest.db=pingcap/tidb:v8.5.4`) and on MySQL 8.4. CI now runs TiDB too.
- The production Docker image ran with Render's free limits (**512 MB RAM, 0.1 CPU**) against TiDB with `SPRING_PROFILES_ACTIVE=prod,free`: Flyway created the tables, the app was healthy after about **2 minutes**, and used about **300 MB** of memory.
- The browser run-through (`e2e/acceptance.mjs`, all 8 acceptance scenarios plus devices and mobile) passed against that container.

Not tested from here: the real TiDB Cloud and Render accounts (they need your sign-in), and the TLS connection to TiDB Cloud. The TLS setting follows TiDB Cloud's docs, which say Java trusts its certificate by default.
