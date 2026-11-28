# Ticket-Booking-Application

## Overview

Ticket-Booking-Application is a Spring Boot API for managing ticket bookings. It uses PostgreSQL for persistence and Docker Compose for local development and integration testing.

## Run locally

### Prerequisites

- Docker and Docker Compose
- JDK 21 (only needed to run the app without Docker or to run tests) 
- Git

### Option 1: Run everything with Docker (recommended)

```bash
git clone https://github.com/Prantascode/Ticket-Booking-Application.git 
cd ticketing
docker compose -f docker/docker-compose.yml up --build
```

Wait for a log line like `Started TicketingApplication in ... seconds`. The API is then available at **http://localhost:8085**. 

To stop everything:

```bash
docker compose -f docker/docker-compose.yml down
```

Add `-v` to also delete the database volume and start from a clean database.

### Option 2: Run the app from Maven, with only the database in Docker

```bash
docker compose -f docker/docker-compose.yml up -d db
./mvnw spring-boot:run
```

On Windows PowerShell, use `.\mvnw spring-boot:run`.

### Configuration

| Setting | Default | Notes |
|---|---|---|
| App port | `8085` (host) | Mapped to `8080` inside the container |
| Database | PostgreSQL in Docker | Credentials are in `docker-compose.yml` / `.env` <!-- TODO --> |

### Run the tests

```bash
./mvnw verify
```

Docker must be running, because integration tests start a real PostgreSQL container with Testcontainers. This is the same command that CI runs on every push.

### Check that it works

The API requires authentication, so an unauthenticated request returns `401`. Every response, including errors, carries an `X-Correlation-Id` header:

```bash
curl -i localhost:8085/api/users/00000000-0000-0000-0000-000000000000
```

You can send your own id, and the app will echo it back and include it in every log line for that request:

```bash
curl -i -H "X-Correlation-Id: test-123" localhost:8085/api/users/00000000-0000-0000-0000-000000000000
```

To find all log lines for one request:

```bash
docker logs ticketing-app 2>&1 | grep "test-123"
```

On Windows PowerShell:

```powershell
docker logs ticketing-app 2>&1 | Select-String "test-123"
```

### Troubleshooting

- **`Connection refused`**: the app isn't running yet, or the port isn't published. Check `docker ps`.
- **Old behavior after code changes**: rebuild the image with `docker compose -f docker/docker-compose.yml up --build`.
- **Port already in use**: change the left side of the port mapping in `docker-compose.yml` (for example `8086:8080`).
- **Tests fail to start**: make sure Docker is running.