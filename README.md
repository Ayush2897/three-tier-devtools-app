# DevTools Toolbox: Three-Tier App

A developer toolbox (JSON formatter, Base64, IPv4 subnet calculator and more) built as a **three-tier application** and containerised with **Docker**. A Kubernetes deployment is the next milestone.

| Tier | Folder | Stack | Port |
|------|--------|-------|------|
| Frontend | [frontend/](frontend) | Next.js 16 (React 18, App Router) | 3000 |
| Backend | [backend/](backend) | Java 21, Spring Boot 3.3, Maven, Spring Data JPA | 5000 |
| Database | [database/](database) | PostgreSQL 16 | 5432 |

## Architecture

```
Browser ──► Frontend (Next.js :3000) ──/api/*──► Backend (Spring Boot :5000) ──► PostgreSQL (:5432)
                 │                                        ▲
                 └── proxy reads BACKEND_URL at runtime ──┘
```

The browser only talks to the frontend. A proxy route in [frontend/app/api/[...path]/route.js](frontend/app/api/[...path]/route.js) forwards `/api/*` to the backend, using the `BACKEND_URL` environment variable (read at runtime, so one image works in any environment).

## Features

- JSON formatter, validator and minifier (indent and sort-keys options)
- Base64 encode/decode, including URL-safe
- IPv4 subnet calculator with CIDR split into smaller subnets
- URL encode/decode
- Hash generator (MD5, SHA-1, SHA-256, SHA-512)
- JWT decoder (does not verify signatures)
- UUID generator
- Timestamp converter
- History of the last 20 actions, stored in PostgreSQL

## Quick start with Docker Compose

Requires Docker Desktop.

```bash
docker compose up -d --build
```

Open http://localhost:3000. The badge in the top right should say **API online**.

| Service | Image | Published port |
|---------|-------|----------------|
| `frontend` | built from [frontend/Dockerfile](frontend/Dockerfile) | 3000 |
| `backend` | built from [backend/Dockerfile](backend/Dockerfile) | 5000 (for testing; not needed in production) |
| `db` | `postgres:16-alpine`, data in the `pgdata` volume | none |

Useful commands:

```bash
docker compose ps                  # status of the three services
docker compose logs -f backend     # follow backend logs
docker compose down                # stop and remove containers (data is kept)
docker compose down -v             # also delete the database volume
```

Quick checks:

```bash
curl localhost:3000/api/health     # through the frontend proxy: {"status":"ok"}
curl localhost:5000/api/health     # directly against the backend
```

> The credentials in `docker-compose.yml` are for local development only. Never reuse them anywhere real.

## Docker images

- **Backend:** multi-stage build. A Maven and JDK 21 stage builds the jar, and a slim JRE 21 stage runs it as a non-root user.
- **Frontend:** multi-stage build on `node:20-alpine`. The runtime stage installs production dependencies only and runs as the non-root `node` user.
- Both folders have a `.dockerignore` so `node_modules`, `.next` and `target` stay out of the build context.

## Configuration

**Frontend**

| Variable | Default | Notes |
|----------|---------|-------|
| `BACKEND_URL` | `http://localhost:5000` | In Compose: `http://backend:5000` (service name and the backend's internal port) |

**Backend**

| Variable | Default |
|----------|---------|
| `PORT` | `5000` |
| `DB_HOST` | `localhost` |
| `DB_PORT` | `5432` |
| `DB_NAME` | `devtools` |
| `DB_USER` | `devtools` |
| `DB_PASSWORD` | `devtools` |

The backend creates the `history` table itself on startup (Hibernate `ddl-auto: update`) and **fails to start if the database is unreachable**. Compose handles this with a database healthcheck and `depends_on: condition: service_healthy`. [database/init.sql](database/init.sql) is an optional equivalent schema.

**Health endpoints**

| Endpoint | Purpose |
|----------|---------|
| Frontend `GET /healthz` | Liveness and readiness |
| Backend `GET /api/health` | Simple status |
| Backend `GET /actuator/health/liveness` and `/readiness` | Spring Actuator probes (suited to Kubernetes) |
| Backend `GET /actuator/health` | Includes the database |

## Run locally without containers

Requires JDK 21 (or newer), Maven, Node 20+ and a PostgreSQL with database, user and password `devtools`.

```bash
# backend
cd backend && mvn spring-boot:run

# frontend (new terminal)
cd frontend && npm install && npm run dev      # http://localhost:3000
```

## Tests

No database is needed.

| Tier | Command | Covers |
|------|---------|--------|
| Backend | `cd backend && mvn test` | Tool logic, REST endpoints (MockMvc), history service, error handling (400, 404, 503) |
| Frontend | `cd frontend && npm test` | API helper, `/api` proxy route, page and tab behaviour, components (Vitest and React Testing Library) |

## API

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/json` | Format, validate or minify JSON |
| POST | `/api/base64` | Base64 encode or decode |
| POST | `/api/url` | URL encode or decode |
| POST | `/api/hash` | Hash text |
| POST | `/api/subnet` | Subnet calculation, optional split with `newPrefix` |
| POST | `/api/jwt` | Decode a JWT |
| POST | `/api/uuid` | Generate UUIDs |
| POST | `/api/timestamp` | Convert timestamps and dates |
| GET, DELETE | `/api/history` | List or clear history |
| GET | `/api/health` | Health check |

Example:

```bash
curl -X POST localhost:3000/api/subnet \
  -H "Content-Type: application/json" \
  -d '{"cidr":"10.0.0.0/24","newPrefix":26}'
```

## Roadmap

- [x] Three-tier application with tests
- [x] Dockerfiles for the frontend and backend
- [x] Docker Compose setup
- [ ] Kubernetes manifests (Namespace, Secret, StatefulSet and PVC for the database, Deployments and Services, ConfigMap, probes, Ingress)
- [ ] CI pipeline with GitHub Actions (tests and image builds)
