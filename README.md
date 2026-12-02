# CineReserve

CineReserve is a modular movie ticket booking application. It follows the agreed React + Vite, Java 21 + Spring Boot, MySQL, and REST architecture. Business capabilities live in a modular monolith; the booking coordinator persists workflow state and performs compensation when a step fails.

## Development roadmap

| Milestone | Branch | Scope | Status |
| --- | --- | --- | --- |
| Repository foundation | `main` / `develop` | Monorepo layout, local MySQL, module boundaries | Implemented |
| User management | `feature/user-management` | Registration, login, JWT, roles, profile | Implemented |
| Movie management | `feature/movie-management` | Movie catalogue and discovery | Implemented |
| Theatre management | `feature/theatre-management` | Theatres, screens, seats | Implemented |
| Show management | `feature/show-management` | Schedules, pricing, overlap prevention | Implemented |
| Seat management | `feature/seat-management` | Per-show seat inventory and expiring locks | Implemented |
| Booking management | `feature/booking-management` | Pending/confirmed bookings and cancellation | Implemented |
| Payment management | `feature/payment-management` | Provider contract, demo provider, gateway integration | Implemented (demo provider) |
| Ticket management | `feature/ticket-management` | Ticket references, QR codes, validation | Implemented |
| Notification management | `feature/notification-management` | Booking and cancellation notices | Implemented (in-app; SMTP optional) |
| Admin dashboard | `feature/admin-dashboard` | Operations and reporting UI | Implemented |
| Orchestration | `feature/orchestration` | Booking workflow, recovery and compensation | Implemented |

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
- `GET /api/movies` and `GET /api/shows?movieId=<id>` — browse films and upcoming showtimes.
- `GET /api/shows/<id>/seats` — view show-specific seat availability.
- `POST /api/bookings` — create a pending booking (JWT plus an `Idempotency-Key` header).
- `POST /api/checkout/bookings/<reference>` — run the payment/confirmation/ticket workflow.
- `GET /api/bookings` — view the signed-in customer's booking history.

Public registration creates customer accounts only. Admin access is provisioned at backend startup through environment configuration; public registration cannot assign elevated roles.

For local admin access, set `ADMIN_EMAIL`, `ADMIN_PASSWORD` (at least 8 characters), and optionally `ADMIN_NAME` before starting the backend. The admin account is created once and is not overwritten on later starts. Do not use these local values in production.

Show schedules use the configured theatre-local time zone. The default is `Asia/Kolkata`; set `APP_TIME_ZONE` before starting the backend to use another zone.

Checkout currently uses an explicit demo payment provider. It records successful/declined demo attempts and simulated refunds; it does not charge money. A live gateway adapter and webhook signature verification require gateway credentials and should be enabled only for a configured provider.

Notifications appear in the signed-in inbox. Email delivery is optional; set `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, and `MAIL_FROM` to enable SMTP. Without those settings, notifications remain in-app and delivery is recorded as simulated.

OpenAPI documentation is available at `http://localhost:8080/swagger-ui/index.html` when the backend is running.

## Configuration

Never commit real credentials or payment secrets. Local configuration belongs in environment variables or an untracked `.env` file. The application will ship with a demo payment provider only; real payments require explicit gateway credentials and webhook verification.
