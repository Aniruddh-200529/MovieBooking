# CineReserve

CineReserve is a modular movie ticket booking application. The implementation follows the agreed React + Vite, Java 21 + Spring Boot, MySQL, and REST architecture. Business capabilities live in a modular monolith; booking coordination will be implemented as a persisted workflow rather than as autonomous AI agents.

## Development roadmap

| Milestone | Branch | Scope | Status |
| --- | --- | --- | --- |
| Repository foundation | `main` / `develop` | Monorepo layout, local MySQL, module boundaries | In progress |
| User management | `feature/user-management` | Registration, login, JWT, roles, profile | In progress |
| Movie management | `feature/movie-management` | Movie catalogue and discovery | Implemented |
| Theatre management | `feature/theatre-management` | Theatres, screens, seats | Implemented |
| Show management | `feature/show-management` | Schedules, pricing, overlap prevention | Implemented |
| Seat management | `feature/seat-management` | Per-show seat inventory and expiring locks | Implemented |
| Booking management | `feature/booking-management` | Pending/confirmed bookings and cancellation | Implemented |
| Payment management | `feature/payment-management` | Provider contract, demo provider, gateway integration | Implemented (demo provider) |
| Ticket management | `feature/ticket-management` | Ticket references, QR codes, validation | Implemented |
| Notification management | `feature/notification-management` | Booking and cancellation notices | Implemented (in-app; SMTP optional) |
| Admin dashboard | `feature/admin-dashboard` | Operations and reporting UI | Implemented |
| Orchestration | `feature/orchestration` | Booking workflow, recovery and compensation | Planned |

## Branch workflow

`main` is the stable release line, `develop` is the integration line, and each feature branch owns one module. Start each module from the current `develop` branch, complete its API and persistence contract, then merge it into `develop` before starting dependent modules. Promote integrated, reviewable increments to `main`.

## Repository layout

```text
frontend/       React customer/admin web app
backend/        Spring Boot modular monolith
infra/          Local development services
```

## Local prerequisites

- Java 21
- Maven 3.9+
- Node.js 20+
- Docker Desktop (for MySQL)

Start the database with `docker compose -f infra/compose.yaml up -d`.

### Backend

From `backend/`, run `mvn spring-boot:run`. The API listens on `http://localhost:8080`.

### Frontend

From `frontend/`, run `npm install` and then `npm run dev`. Open `http://localhost:5173`.

### First API endpoints

- `POST /api/auth/register` — create a customer account and return a bearer token.
- `POST /api/auth/login` — authenticate and return a bearer token.
- `GET /api/users/me` — return the signed-in account (requires `Authorization: Bearer <token>`).

The first module creates customer accounts only. Admin access will be provisioned through a controlled operator process in the admin module; public registration cannot assign elevated roles.

For local admin access, set `ADMIN_EMAIL`, `ADMIN_PASSWORD` (at least 8 characters), and optionally `ADMIN_NAME` before starting the backend. The admin account is created once and is not overwritten on later starts. Do not use these local values in production.

Checkout currently uses an explicit demo payment provider. It records successful/declined demo attempts and simulated refunds; it does not charge money. A live gateway adapter and webhook signature verification require gateway credentials and should be enabled only for a configured provider.

Notifications appear in the signed-in inbox. Email delivery is optional; set `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, and `MAIL_FROM` to enable SMTP. Without those settings, notifications remain in-app and delivery is recorded as simulated.

## Configuration

Never commit real credentials or payment secrets. Local configuration belongs in environment variables or an untracked `.env` file. The application will ship with a demo payment provider only; real payments require explicit gateway credentials and webhook verification.
