# MovieBooking (CineReserve)

CineReserve is an end-to-end movie ticket booking application. Customers can find films, choose a cinema and show, reserve seats, complete a demo checkout, and access tickets. Administrators can manage the catalogue and venues, monitor bookings, validate tickets, and cancel shows with booking, refund, and ticket cleanup.

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Repository layout](#repository-layout)
- [Branches](#branches)
- [Run locally](#run-locally)
- [Configuration](#configuration)
- [Test](#test)
- [API overview](#api-overview)
- [Payment and email behavior](#payment-and-email-behavior)

## Features

- Customer registration, login, JWT authentication, and role-based authorization.
- Movie discovery and showtime browsing.
- Theatre, screen, and seat-layout management.
- Per-show seat inventory with expiring holds and concurrency protection.
- Idempotent pending bookings and checkout workflows.
- Payment workflow with an injectable demo provider and compensating refund behavior.
- Ticket issuance, QR verification codes, one-time validation, and cancellation invalidation.
- In-app booking, cancellation, and refund notifications; optional SMTP delivery.
- Admin dashboard for catalogue operations, booking monitoring, ticket validation, and show scheduling.
- Dedicated show-cancellation workflow that hides a show from new bookings, cancels active bookings, refunds captured demo payments, voids tickets, notifies customers, and retries incomplete work.
- OpenAPI documentation and a live edge-case harness.
- One-command Docker startup with service health checks and browser launch.

## Architecture

The backend is a Spring Boot modular monolith. Domain code is grouped by capability under `backend/src/main/java/com/cinereserve/modules/`; shared authentication and runtime configuration live under `config/`. The booking workflow coordinator persists its progress and applies compensating actions when a later step fails. MySQL stores application data; JPA manages persistence. The React/Vite client calls the REST API.

```text
frontend (React + Vite)
        │ JSON REST + JWT
        ▼
backend (Java 21 + Spring Boot)
  user · movie · theatre · show · seat · booking
  payment · ticket · notification · orchestration · admin
        │ JPA
        ▼
MySQL 8.4 (Docker Compose)
```

## Repository layout

```text
backend/            Spring Boot API, Docker build, and edge-test harness
frontend/           React app, production Docker build, and Nginx API proxy
docker-compose.yml  MySQL, API, and web app services
start.ps1           Windows launcher that starts and opens the full app
```

## Branches

- `main` is the stable, runnable software line.
- `develop` is the integration line for completed and in-progress module work.
- `feature/<module>` branches hold the module implementation history. The repository includes branches for user, movie, theatre, show, seat, booking, payment, ticket, notification, admin dashboard, orchestration, and show cancellation.

Start new module work from `develop`, commit it on a focused `feature/<module>` branch, merge it back to `develop`, and promote a verified release from `develop` to `main`. The branches are pushed individually so the implementation history remains reviewable.

## Run locally

### Quick start (Windows + Docker Desktop)

Install and start Docker Desktop once. From the repository root, run:

```powershell
.\start.ps1
```

The launcher validates the Compose configuration, builds and starts MySQL, the API, and the web app, waits for each service and the browser-facing API to become ready, and opens `http://localhost:3001`. The first launch downloads and builds the container images; later starts reuse them. The app comes with sample films, a cinema, seats, and showtimes. Running the launcher again reuses the same Compose project and containers.

On macOS or Linux, run `docker compose up --build -d` from the repository root, then open `http://localhost:3001`.

Local demo admin login:

- Email: `admin@cinereserve.local`
- Password: `CineReserve-Local-2026!`

These defaults are for local evaluation only. Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` before launch to use different values. An admin account already stored in the database is not overwritten when these values change.

Use `docker compose stop` to stop the services while preserving their containers and database volume, then `docker compose start` to restart them. `docker compose up --build -d` starts or updates the app and is safe to repeat. `docker compose down` removes this project's containers and network but keeps the named database volume. Do not use `docker compose down -v` unless you intentionally want to delete this project's database data. View service status with `docker compose ps --all` and logs with `docker compose logs -f`.

The browser-facing API is available at `http://localhost:3001/api`; Swagger is at `http://localhost:3001/swagger-ui/index.html`.

Compose uses the stable project name `moviebooking` and generated service container names. MySQL listens on port `3306` inside the Compose network and is published on `127.0.0.1:3307` for local tools. The API connects to `mysql:3306` inside the Compose network. These defaults let the app run alongside an older local CineReserve stack using ports `3000` and `3306`; that older stack and its data are not changed by this project.

### Manual startup

Use manual startup if you prefer to run the frontend and backend outside Docker.

Prerequisites:

- Java 21
- Maven 3.9 or later
- Node.js 20 or later with npm
- Docker Desktop with Docker Compose

### 1. Start MySQL

From the repository root:

```powershell
docker compose up -d mysql
docker compose ps
```

Wait for the `mysql` service to report healthy with `docker compose ps --all`. The default local database is `cinereserve`; use port `3307` from the host. Compose persists data in its named project volume. The API container connects to the database on `mysql:3306`.

### 2. Start the API

Set an admin login before starting the backend. Public registration only creates customer accounts.

```powershell
$env:ADMIN_EMAIL = 'admin@example.test'
$env:ADMIN_PASSWORD = 'choose-a-local-password'
cd backend
mvn spring-boot:run
```

The API runs at `http://localhost:8080`. If Maven is not installed, use the bundled Windows Maven command from the repository root:

```powershell
.\.tools\apache-maven-3.9.9\bin\mvn.cmd -f backend\pom.xml spring-boot:run
```

The development initializer creates sample films, a cinema, a screen, seats, and upcoming shows on an empty database. It creates the configured admin user once; changing the environment password later does not reset an existing account.

### 3. Start the frontend

In another terminal:

```powershell
cd frontend
npm ci
npm run dev
```

Open `http://localhost:5173`. The API defaults to `http://localhost:8080/api`; copy `frontend/.env.example` to `frontend/.env.local` to override `VITE_API_URL`.

## Configuration

The backend accepts the following environment variables. The defaults are for local development only.

| Variable | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8080` | API port |
| `DB_URL` | `jdbc:mysql://localhost:3307/cinereserve?createDatabaseIfNotExist=true&serverTimezone=UTC` | JDBC connection URL for a backend run directly on the host; Compose uses `mysql:3306` |
| `DB_USERNAME` | `cinereserve` | Database user |
| `DB_PASSWORD` | `cinereserve_local` | Database password |
| `ADMIN_EMAIL` | unset | Create the initial admin account |
| `ADMIN_PASSWORD` | unset | Initial admin password (at least 8 characters) |
| `ADMIN_NAME` | `Site Admin` | Initial admin display name |
| `JWT_SECRET` | local development value | JWT signing secret; use a unique secret of at least 32 bytes outside development |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime in milliseconds |
| `FRONTEND_ORIGIN` | `http://localhost:5173` | Allowed browser origin |
| `SEAT_LOCK_MINUTES` | `5` | Seat-hold duration |
| `SEAT_EXPIRY_SCAN_MS` | `30000` | Seat-hold cleanup interval |
| `BOOKING_EXPIRY_SCAN_MS` | `30000` | Pending-booking cleanup interval |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | unset | Optional SMTP delivery settings |

Docker Compose defaults can be overridden with `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `MYSQL_PORT` (default `3307`), and `APP_PORT` (default `3001`). The web origin is derived from `APP_PORT`; set `FRONTEND_ORIGIN` only when using a different browser origin. Do not use the local defaults or the development JWT secret for a public deployment. Keep real credentials in environment variables or an ignored `.env` file; never commit secrets.

## Test

Backend unit and repository tests use an isolated in-memory H2 database:

```powershell
cd backend
mvn test
```

Frontend tests and production build:

```powershell
cd frontend
npm ci
npm test
npm run build
```

### Live edge cases

`backend/scripts/Run-LiveEdgeCases.ps1` exercises eight API/database scenarios, including race conditions, payment compensation, expired holds, show cancellation/refunds, past shows, stale seat selection, and repeated cancellation. It intentionally writes test data and creates a temporary MySQL trigger for payment-failure injection. Run it only against a dedicated disposable schema and a test API instance, never against production or a user's real database.

The script expects the test API on port `8081`, seeded demo data, a test admin account, and the Compose MySQL container. The script does not create or remove its schema. With the default local Compose credentials, create a disposable schema and grant the app user access:

```powershell
docker compose exec -T mysql mysql -uroot -plocal_root_only -e "CREATE DATABASE cinereserve_edge_manual; GRANT ALL PRIVILEGES ON cinereserve_edge_manual.* TO 'cinereserve'@'%';"
```

In a second terminal, run the API against that schema with a test-only admin account:

```powershell
$env:PORT = '8081'
$env:DB_URL = 'jdbc:mysql://localhost:3307/cinereserve_edge_manual?serverTimezone=UTC'
$env:DB_USERNAME = 'cinereserve'
$env:DB_PASSWORD = 'cinereserve_local'
$env:ADMIN_EMAIL = 'edge-admin@example.test'
$env:ADMIN_PASSWORD = 'choose-a-test-password'
mvn -f backend\pom.xml spring-boot:run
```

Once the API is ready, run the harness in another terminal:

```powershell
$env:EDGE_TEST_DATABASE = 'cinereserve_edge_manual'
$env:EDGE_TEST_ADMIN_EMAIL = 'edge-admin@example.test'
$env:EDGE_TEST_ADMIN_PASSWORD = 'choose-a-test-password'
$env:EDGE_TEST_MYSQL_ROOT_PASSWORD = 'local_root_only'
$env:EDGE_TEST_MYSQL_CONTAINER = (docker compose ps --quiet mysql).Trim()
.\backend\scripts\Run-LiveEdgeCases.ps1
```

Stop the test API and drop the disposable schema when finished:

```powershell
docker compose exec -T mysql mysql -uroot -plocal_root_only -e "DROP DATABASE cinereserve_edge_manual;"
```

Change the example database credentials if Compose was configured with custom values.

## API overview

All API routes are under `/api`. In Docker, interactive API documentation is available at `http://localhost:3001/swagger-ui/index.html`. For a backend started directly on the host, it is available at `http://localhost:8080/swagger-ui/index.html`.

| Capability | Routes |
| --- | --- |
| Authentication | `POST /auth/register`, `POST /auth/login`, `GET /users/me` |
| Catalogue | `GET /movies`, `GET /theatres`, `GET /shows`, `GET /shows/{id}/seats` |
| Seat holds | `POST /shows/{id}/seats/lock`, `DELETE /shows/{id}/seats/lock` |
| Booking | `POST /bookings`, `GET /bookings`, `GET /bookings/{reference}` |
| Checkout | `POST /checkout/bookings/{reference}` |
| Tickets | `GET /tickets/bookings/{reference}`, admin `POST /tickets/validate` |
| Payments and notices | `GET /payments/bookings/{reference}`, `GET /notifications` |
| Admin operations | `/admin/dashboard`, admin movie/theatre/show management |
| Show cancellation | Admin `POST /shows/{id}/cancel`; admin `GET /shows/admin` |

Protected routes require `Authorization: Bearer <token>`. Booking creation requires an `Idempotency-Key` header. Admin routes require an account with the `ADMIN` role.

## Payment and email behavior

The default payment provider is a demo provider. Checkout records simulated success or decline outcomes; it does not charge money. A real payment gateway requires a provider adapter, credentials, webhook signature checks, and separate deployment configuration. Show-cancellation refunds are simulated by the demo provider as well.

Notifications are stored in the in-app inbox. If SMTP settings are absent, delivery is recorded as simulated and no external email is sent.
