# Order Platform

Order processing for an online store, built as Java microservices that communicate through Apache Kafka. The goal is that every order ends either confirmed or cancelled, without overselling and without leaving stock reserved.

## Status

The project is under development.

| Service | Responsibility | Status |
| --- | --- | --- |
| `order-service` | Orders API and order status | Foundation ready: PostgreSQL connection and health check. The orders API is next. |
| `inventory-service` | Stock reservation and release | Planned |
| `payment-service` | Simulated payment processing | Planned |
| `notification-service` | Customer notifications | Planned |

Kafka will be added together with `inventory-service`.

## Tech stack

Java 25, Spring Boot 4.2, PostgreSQL 18, Docker Compose, JUnit, Testcontainers, ArchUnit and GitHub Actions.

## Getting started

Requirements: Git and Docker with Docker Compose.

1. Clone the repository:

   ```bash
   git clone https://github.com/raphaelfurtado/order-platform.git
   cd order-platform
   ```

2. Create the local configuration file:

   ```bash
   cp .env.example .env
   ```

3. Start the database and the service:

   ```bash
   docker compose up -d --build --wait
   ```

4. Open <http://localhost:8080/actuator/health>. The response should contain `"status":"UP"`.

To stop everything, run `docker compose down`. Database data is kept.

## Configuration

Set these variables in `.env`:

| Variable | Default | Description |
| --- | --- | --- |
| `ORDER_SERVICE_PORT` | `8080` | Port of `order-service` on your machine |
| `POSTGRES_PORT` | `5433` | Port of PostgreSQL on your machine |
| `ORDER_DB_USER` | `orders` | Database user |
| `ORDER_DB_PASSWORD` | None (required) | Database password. `.env.example` has a value for local use only. |

## Running the tests

Requirements: JDK 25 or 26, and Docker running. Maven does not need to be installed.

```bash
./mvnw verify
```

In PowerShell, use `.\mvnw.cmd verify`. To run only the tests that don't need Docker, use `./mvnw test`.

## Documentation

The detailed documentation is in Portuguese:

- [Architecture](.docs/ARCHITECTURE.md)
- [Business rules](.docs/BUSINESS.md)
- [Development guide](.docs/DEVELOPMENT.md)
- [Testing](.docs/QA.md)
- [Specs](.specs/)
