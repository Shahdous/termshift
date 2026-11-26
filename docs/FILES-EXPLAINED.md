# The key files, explained

Short enough to say out loud in an interview.

## Overall shape

One repo, two apps. `backend/` is the API, `web/` is the browser app, and they only talk over HTTP. That split is what lets the Expo mobile app reuse the same API later.

## Backend

**`backend/pom.xml`**
Maven build file. Inherits versions from `spring-boot-starter-parent`, so I don't pin each library. Dependencies: Web (REST + embedded Tomcat), Data JPA (database access), Actuator (health checks), Flyway (migrations), the Postgres driver, and Testcontainers for tests. I left out Spring Security until the auth step, because adding it locks every endpoint by default.

**`backend/mvnw`**
Maven Wrapper. Anyone can build with the exact Maven version without installing it, including CI.

**`TermShiftApplication.java`**
The entry point. `@SpringBootApplication` turns on component scanning and auto-configuration, which is how Spring finds the controller and builds a database connection pool from the config.

**`hello/HelloController.java`**
`GET /api/hello`. It reads a row that Flyway inserted and asks Postgres for `now()`. A success proves the whole chain: browser → API → database → migrations ran. The response is a Java `record`, which Jackson turns into JSON. The `JdbcTemplate` comes in through the constructor (constructor injection), which makes it easy to test.

**`config/CorsConfig.java`**
Browsers block a page on `vercel.app` from calling an API on `onrender.com` unless the API says that origin is allowed. This reads the allowed origins from `CORS_ALLOWED_ORIGINS`, so production only trusts my own web domain instead of `*`.

**`application.yml`**
All configuration, with environment variables for anything that differs per environment: `${DATABASE_URL:jdbc:postgresql://localhost...}` means "use the env var, or this local default". This follows the twelve-factor rule: config in the environment, secrets never in git. Other choices:
- `server.port: ${PORT:8080}` because Render tells the app which port to use.
- Hikari pool of 5 with `minimum-idle: 0`, so idle connections close and Neon's free database can scale to zero.
- `ddl-auto: validate`: Hibernate never changes the schema. Flyway owns it.
- `open-in-view: false`: database sessions don't stay open during the whole web request.
- Actuator exposes only `health` and `info`, with liveness and readiness probes.

**`db/migration/V1__create_greeting.sql`**
Flyway runs files in version order on startup and records each one in `flyway_schema_history`, so every environment ends up with the same schema. You never edit a migration that already ran; you add `V2__...`.

**`HelloIntegrationTest.java`**
Starts the real app on a random port against a real Postgres in Docker (Testcontainers). `@ServiceConnection` wires the container's URL into Spring automatically. It tests through HTTP, the way a client would. Why not H2? Because H2 isn't Postgres, and tests that pass on H2 can still fail in production.

**`backend/Dockerfile`**
Multi-stage build. Stage 1 uses a Maven image to compile; it copies `pom.xml` first so Docker caches downloaded dependencies when only code changes. Stage 2 is a small JRE-only Alpine image with just the jar, running as a non-root user. The JVM flags fit Render's 512 MB:
- `MaxRAMPercentage=75`: the JVM is container-aware, so heap is 75% of the container's memory.
- `UseSerialGC`: the lightest collector, right for a fraction of a CPU.
- `Xss512k` and 20 Tomcat threads: fewer and smaller thread stacks.
- `TieredStopAtLevel=1`: faster startup and less JIT memory; peak speed doesn't matter at this scale.
- `ExitOnOutOfMemoryError`: crash cleanly so Render restarts it, instead of limping.
Locally it used about 160 MB of the 512 MB limit.

## Web

**`web/src/api.ts`**
The one place that knows the API's address. `VITE_API_URL` is read at build time; Vite only exposes variables that start with `VITE_`, which stops server secrets from leaking into the browser bundle.

**`web/src/main.tsx`**
Mounts React and wraps the app in TanStack Query's `QueryClientProvider`.

**`web/src/App.tsx`**
`useQuery` fetches `/api/hello` and gives back `isPending`, `error` and `data`, so I don't hand-write loading state with `useEffect`. It retries with exponential backoff because the free API sleeps and needs up to a minute to wake.

**`web/src/App.test.tsx`**
Vitest + Testing Library. It mocks `fetch` and checks what the user would see, not implementation details.

**`web/vercel.json`**
Sends every path to `index.html`, so client-side routes still work when someone refreshes on `/schedule`.

**`web/Dockerfile`**
Only for `docker compose`: builds the static files and serves them with nginx. Vercel builds the site itself.

## Repo root

**`docker-compose.yml`**
`docker compose up --build` runs Postgres, the API and the web app, so a reviewer can try it in one command. The API waits for the database's health check before starting, and is capped at 512 MB to match Render.

**`.github/workflows/ci.yml`**
Two parallel jobs on every PR and on pushes to main. Backend: `./mvnw verify` (unit and Testcontainers tests) and a Docker image build, so a broken Dockerfile is caught before Render tries it. Web: `npm ci`, lint, test, build. Maven and npm caches make reruns faster.

**`.gitignore` / `.env.example`**
Build output, `node_modules` and every `.env` file stay out of git. `.env.example` documents which variables exist, with safe local values.

## Questions you might get

- *Why health/liveness for the uptime pinger?* It checks that the process is alive without touching the database, so the pinger keeps Render awake without keeping Neon awake.
- *How do schema changes reach production?* Add a Flyway migration, merge, Render redeploys, Flyway applies it on startup before the app takes traffic.
- *Where are the secrets?* In Render's and Vercel's environment settings. The repo only has local defaults.
