# Deploying TermShift for $0

Order matters: database first (the API needs its URL), then the API (the web app needs its URL), then the web app, then go back and tell the API which web origin to trust.

Sign up for each service with your GitHub account. None of them asks for a card.

## 1. Database on Neon

1. Go to https://neon.com and sign up with GitHub.
2. Create a project:
   - **Name:** `termshift`
   - **Postgres version:** 17
   - **Region:** AWS US East 2 (Ohio). Pick this so the database sits next to the Render API in step 2.
3. On the project dashboard, click **Connect**.
4. Turn **Connection pooling off**. Flyway migrations are happier on a direct connection, and the API keeps its own small pool.
5. You'll see a string like:
   ```
   postgresql://neondb_owner:AbC123xyz@ep-cool-name-a1b2c3d4.us-east-2.aws.neon.tech/neondb?sslmode=require
   ```
   Split it into the three values the API needs. Note the `jdbc:` prefix, and that the user and password move out of the URL:

   | Variable | Value from the example |
   |---|---|
   | `DATABASE_URL` | `jdbc:postgresql://ep-cool-name-a1b2c3d4.us-east-2.aws.neon.tech/neondb?sslmode=require` |
   | `DATABASE_USERNAME` | `neondb_owner` |
   | `DATABASE_PASSWORD` | `AbC123xyz` |

Keep these somewhere private (a password manager). Never put them in the repo.

You don't need to create any tables. Flyway creates them when the API starts.

## 2. API on Render

1. Go to https://render.com and sign up with GitHub. Give Render access to the `termshift` repo.
2. Click **New > Web Service** and pick the `termshift` repo.
3. Fill in:
   - **Name:** `termshift-api` (this becomes `https://termshift-api.onrender.com`; if the name is taken, Render adds a suffix, so note your real URL)
   - **Language:** Docker
   - **Branch:** `main`
   - **Region:** Ohio (US East)
   - **Root Directory:** `backend`
   - **Instance Type:** Free
4. Under **Environment Variables**, add:

   | Key | Value |
   |---|---|
   | `DATABASE_URL` | the `jdbc:postgresql://...` value from step 1 |
   | `DATABASE_USERNAME` | from step 1 |
   | `DATABASE_PASSWORD` | from step 1 |
   | `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` for now; you'll change it in step 4 |

   Don't set `PORT`. Render sets it and the app reads it.
5. Under **Advanced**:
   - **Health Check Path:** `/actuator/health/liveness`
   - **Auto-Deploy:** if you see the option "After CI checks pass", choose it, so a red CI run never deploys. Otherwise leave it "On Commit".
6. Click **Deploy Web Service**. The first build takes 5 to 10 minutes.
7. Check it: open `https://<your-api>.onrender.com/api/hello`. You should see:
   ```json
   {"message":"Hello from TermShift","databaseTime":"..."}
   ```
   If it fails, open the **Logs** tab. A `PKIX`, `password authentication failed` or `UnknownHost` error means one of the three database values is wrong.

## 3. Web on Vercel

1. Go to https://vercel.com and sign up with GitHub (Hobby plan).
2. Click **Add New > Project** and import the `termshift` repo.
3. Fill in:
   - **Root Directory:** click Edit and choose `web`
   - **Framework Preset:** Vite (detected automatically)
   - Leave the build and output settings as they are.
4. Under **Environment Variables**, add:

   | Key | Value |
   |---|---|
   | `VITE_API_URL` | `https://<your-api>.onrender.com` (no trailing slash) |

5. Click **Deploy**. When it finishes, Vercel shows your URL, something like `https://termshift.vercel.app`.

`VITE_` variables are baked in at build time. If you change `VITE_API_URL` later, redeploy (Deployments > ... > Redeploy).

## 4. Tell the API to trust the web app

1. In Render, open `termshift-api` > **Environment**.
2. Set `CORS_ALLOWED_ORIGINS` to your Vercel URL, for example `https://termshift.vercel.app`. No trailing slash. To keep local dev working too, use a comma: `https://termshift.vercel.app,http://localhost:5173`.
3. Save. Render redeploys by itself.
4. Open your Vercel URL. After the API wakes up you should see "Hello from TermShift" and the database time.

If the page says "Could not reach the API", open the browser console. A CORS error means the origin in step 2 doesn't exactly match the URL in your address bar.

Preview deploys (the URLs Vercel makes for pull requests) have different addresses, so they'll get a CORS error. That's expected for now.

## 5. Keep the API awake (optional)

1. Sign up at https://uptimerobot.com (free).
2. Add an **HTTP(s)** monitor for `https://<your-api>.onrender.com/actuator/health/liveness` every 5 minutes.

Use the **liveness** URL, not plain `/actuator/health`. Liveness doesn't touch the database, so Neon can still go to sleep and you don't burn through its free compute hours. One always-on free service fits inside Render's 750 free hours a month.

## Environment variables at a glance

| Where | Variable | Example |
|---|---|---|
| Render | `DATABASE_URL` | `jdbc:postgresql://ep-xxx.us-east-2.aws.neon.tech/neondb?sslmode=require` |
| Render | `DATABASE_USERNAME` | `neondb_owner` |
| Render | `DATABASE_PASSWORD` | (secret) |
| Render | `CORS_ALLOWED_ORIGINS` | `https://termshift.vercel.app,http://localhost:5173` |
| Vercel | `VITE_API_URL` | `https://termshift-api.onrender.com` |

## What happens on every push

- **Pull request:** GitHub Actions runs backend tests (with a real Postgres), builds the Docker image, and lints, tests and builds the web app. Vercel makes a preview deploy.
- **Merge to main:** CI runs again, Render rebuilds and deploys the API (Flyway applies any new migrations on startup), and Vercel deploys the web app.
