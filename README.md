# DevTools Toolbox – Three-Tier App (code only)

Docker and Kubernetes files are intentionally **not** included so you can write them yourself.

| Tier | Folder | Stack | Port |
|------|--------|-------|------|
| Frontend | [frontend/](frontend) | Next.js 14 (React, App Router) | 3000 |
| Backend | [backend/](backend) | Java 21, Spring Boot 3.3, Maven, Spring Data JPA | 5000 |
| Database | [database/](database) | PostgreSQL 16 | 5432 |

Flow: `Browser → Next.js (:3000) → /api/* proxied → Spring Boot (:5000) → PostgreSQL (:5432)`

## Tools
JSON formatter/validator/minifier · Base64 encode/decode (incl. URL-safe) · IPv4 subnet calculator (with split into smaller subnets) · URL encode/decode · Hash generator · JWT decoder · UUID generator · Timestamp converter · History (last 20 actions, kept in PostgreSQL).

## Run locally (no containers)
You need JDK 21, Maven, Node 18+ and a PostgreSQL with database/user/password `devtools`.

```powershell
# backend
cd backend; mvn spring-boot:run            # or: mvn package; java -jar target/devtools-backend.jar
# frontend (new terminal)
cd frontend; npm install; npm run dev      # http://localhost:3000
```

## Tests (no database needed)

| Tier | Command | Covers |
|------|---------|--------|
| Backend | `cd backend; mvn test` | Tool logic (JSON, Base64, subnet, hash, JWT, ...), REST endpoints with MockMvc, history service, error handling (400/503) |
| Frontend | `cd frontend; npm test` | API helper, `/api` proxy route, page/tab behaviour, subnet/history/misc components (Vitest + React Testing Library) |

## What you need to know to containerise it

**Frontend** – `npm ci && npm run build`, start with `npm run start` (port 3000). Env var `BACKEND_URL` (default `http://localhost:5000`) is read **at runtime** by [frontend/app/api/[...path]/route.js](frontend/app/api/[...path]/route.js), so the same image works anywhere – in Kubernetes set it to `http://backend:5000`. Health: `GET /healthz`.

**Backend** – `mvn package` produces `target/devtools-backend.jar` (a good fit for a multi-stage Dockerfile: Maven/JDK build stage → JRE 21 runtime stage). Env vars:

| Variable | Default |
|----------|---------|
| `PORT` | `5000` |
| `DB_HOST` | `localhost` |
| `DB_PORT` | `5432` |
| `DB_NAME` | `devtools` |
| `DB_USER` | `devtools` |
| `DB_PASSWORD` | `devtools` |

Health probes (Spring Actuator): `GET /actuator/health/liveness`, `GET /actuator/health/readiness`, `GET /actuator/health` (includes DB). The backend creates the `history` table itself on startup (Hibernate `ddl-auto: update`) and **fails to start if the DB is unreachable**, so in Kubernetes it will restart until PostgreSQL is ready (an `initContainer` waiting for the DB is a nice exercise).

**Database** – official `postgres` image with `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` matching the values above; data in `/var/lib/postgresql/data`. [database/init.sql](database/init.sql) is optional (creates the same table).

Suggested learning path: 3 Dockerfiles → Docker network / compose → Kubernetes Deployments (frontend, backend), StatefulSet + PVC (database), Services (names `backend` and `postgres` unless you change `BACKEND_URL` / `DB_HOST`), ConfigMap/Secret, probes, Ingress.

## API (backend)
`POST /api/json|base64|url|hash|subnet|jwt|uuid|timestamp`, `GET|DELETE /api/history`, `GET /api/health`.
