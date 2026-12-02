# CineReserve

CineReserve is a modular movie ticket booking application. The implementation follows the agreed React + Vite, Java 21 + Spring Boot, MySQL, and REST architecture. Business capabilities live in a modular monolith; booking coordination will be implemented as a persisted workflow rather than as autonomous AI agents.

## Development roadmap

| Milestone | Branch | Scope | Status |
| --- | --- | --- | --- |
| Repository foundation | `main` / `develop` | Monorepo layout, local MySQL, module boundaries | In progress |
| User management | `feature/user-management` | Registration, login, JWT, roles, profile | In progress |
| Movie management | `feature/movie-management` | Movie catalogue and discovery | Planned |
| Theatre management | `feature/theatre-management` | Theatres, screens, seats | Planned |
| Show management | `feature/show-management` | Schedules, pricing, overlap prevention | Planned |
| Seat management | `feature/seat-management` | Per-show seat inventory and expiring locks | Planned |
| Booking management | `feature/booking-management` | Pending/confirmed bookings and cancellation | Planned |
| Payment management | `feature/payment-management` | Provider contract, demo provider, gateway integration | Planned |
| Ticket management | `feature/ticket-management` | Ticket references, QR codes, validation | Planned |
| Notification management | `feature/notification-management` | Booking and cancellation notices | Planned |
| Admin dashboard | `feature/admin-dashboard` | Operations and reporting UI | Planned |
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

Start the database with `docker compose -f infra/compose.yaml up -d`. Backend and frontend run instructions will be added with their first implementation branches.

## Configuration

Never commit real credentials or payment secrets. Local configuration belongs in environment variables or an untracked `.env` file. The application will ship with a demo payment provider only; real payments require explicit gateway credentials and webhook verification.
