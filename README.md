# timeslot-api

A REST API for managing calendar time slots and meeting bookings, built with Spring Boot 3.2.5 and MySQL 8.

## Tech Stack

| Layer | Technology |
|---|---|
| Runtime | Java 21 / Spring Boot 3.2.5 |
| Persistence | Spring Data JPA + Hibernate 6, MySQL 8, Flyway |
| Validation | Jakarta Bean Validation (`spring-boot-starter-validation`) |
| Observability | Spring Actuator, Micrometer + Prometheus, Brave tracing (traceId/spanId in logs) |
| API Docs | SpringDoc OpenAPI 3 (Swagger UI) |
| Metrics Dashboard | Grafana |
| Build | Maven 3 |
| Container | Docker + Docker Compose |

## Getting Started

### Prerequisites

- Docker and Docker Compose

### Run with Docker Compose

```bash
docker compose up -d --build
```

This starts four containers:

| Container | Port | Description |
|---|---|---|
| `timeslot-api-app` | 8080 | Spring Boot API |
| `timeslot-mysql` | 3306 | MySQL 8 database |
| `timeslot-prometheus` | 9090 | Prometheus metrics scraper |
| `timeslot-grafana` | 3000 | Grafana dashboard (admin / admin) |

The app waits for MySQL to be healthy before starting. Flyway runs migrations automatically on startup.

### Verify

```bash
curl http://localhost:8080/actuator/health
```

### Wipe and restart (clean slate)

```bash
docker compose down -v && docker compose up -d --build
```

## API Reference

Base path: `/api/v1`

Interactive docs: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

### Users — `/api/v1/users`

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/v1/users` | Create a user |
| `GET` | `/api/v1/users/{userId}` | Get a user by ID |

### Calendars — `/api/v1/calendars`

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/v1/calendars/{calendarId}` | Get a calendar by ID |
| `GET` | `/api/v1/calendars/user/{userId}` | Get the calendar that belongs to a user |

### Time Slots — `/api/v1/calendars/{calendarId}/slots`

| Method | Path | Description |
|---|---|---|
| `POST` | `/slots` | Create a time slot (FREE by default) |
| `GET` | `/slots` | List slots (filterable by status, from/to) |
| `GET` | `/slots/{slotId}` | Get a single slot |
| `PUT` | `/slots/{slotId}` | Update a slot's time or status |
| `DELETE` | `/slots/{slotId}` | Delete a slot (not allowed if BOOKED) |
| `GET` | `/slots/availability` | Get FREE/BUSY/BOOKED counts for a time range |

### Meetings — `/api/v1/calendars/{calendarId}/meetings`

| Method | Path | Description |
|---|---|---|
| `POST` | `/meetings/{slotId}/book` | Book a FREE slot as a meeting |
| `GET` | `/meetings` | List meetings (filterable by from/to) |
| `GET` | `/meetings/{meetingId}` | Get a single meeting |
| `DELETE` | `/meetings/{meetingId}` | Cancel a meeting (reverts slot to FREE) |

## Slot Status Flow

```
FREE ──book──► BOOKED ──cancel──► FREE
FREE ──update──► BUSY
BUSY ──update──► FREE
```

A `BOOKED` slot cannot be updated or deleted directly — cancel the meeting first.

Optimistic locking (`@Version` on `TimeSlot`) prevents double-booking under concurrent requests.

## Observability

### Logs

Every log line includes `traceId` and `spanId`:

```
2026-06-30 06:26:08.823 [http-nio-8080-exec-5] INFO  [traceId=6a436180... spanId=95bc...] c.t.s.UserService - Created user id=...
```

HTTP request/response pairs are logged at DEBUG level via `CommonsRequestLoggingFilter`.

Email addresses are masked in logs (`s***@example.com`).

### Metrics

- Prometheus: [http://localhost:9090](http://localhost:9090)
- Grafana: [http://localhost:3000](http://localhost:3000) — login `admin` / `admin`
- Raw metrics: [http://localhost:8080/actuator/prometheus](http://localhost:8080/actuator/prometheus)

## Database Migrations

Managed by Flyway. Never modify an applied migration — add a new versioned file instead.

| Version | Description |
|---|---|
| V1 | Schema — users, calendars, time_slots, meetings |
| V2 | Seed data — two users with calendars and sample time slots |
| V3 | Rename seed users to Syam Sundera and Saritha Elakapalli |

## Development

### Build locally (requires Java 21+)

```bash
mvn clean install
```

### Run tests

```bash
mvn test
```

### Environment variables (Docker Compose defaults)

| Variable | Default | Description |
|---|---|---|
| `DB_HOST` | `mysql` | MySQL host |
| `DB_PORT` | `3306` | MySQL port |
| `DB_NAME` | `timeslotdb` | Database name |
| `DB_USER` | `timeslot` | Database user |
| `DB_PASSWORD` | `timeslot` | Database password |
| `JAVA_TOOL_OPTIONS` | `-Duser.timezone=UTC` | JVM timezone (UTC enforced) |
