# TermShift

Shift scheduling for student workforces: schedules built around class timetables, exam weeks and per-person weekly hour caps.

> Status: walking skeleton. The web app calls the API, which reads from PostgreSQL. Features come next.

## Stack

| Part | Tech | Hosted on (free) |
|---|---|---|
| API | Java 21, Spring Boot 3, Flyway, Actuator | Render (Docker) |
| Database | PostgreSQL 17 | Neon |
| Web | React, TypeScript, Vite, Tailwind, TanStack Query | Vercel |
| CI | GitHub Actions | GitHub |

## Run it locally

You need Docker.

```bash
docker compose up --build
```

- Web: http://localhost:5173
- API: http://localhost:8080/api/hello
- Health: http://localhost:8080/actuator/health

### Without Docker for the apps (faster while coding)

```bash
docker compose up -d db          # just Postgres
cd backend && ./mvnw spring-boot:run
cd web && npm install && npm run dev
```

### Tests

```bash
cd backend && ./mvnw verify      # needs Docker: Testcontainers starts a real Postgres
cd web && npm test
```

## Note on the free tier

The API sleeps after 15 minutes without traffic, so the first visit can take about a minute. The web app shows a "waking up" message and retries.

## Deploying

See [docs/DEPLOY.md](docs/DEPLOY.md).
