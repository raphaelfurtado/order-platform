# Order Platform

Order processing for an online store, built as Java microservices that communicate through Apache Kafka. The goal is that every order ends either confirmed or cancelled, without overselling and without leaving stock reserved.

## Status

The project is under development.

| Service | Responsibility | Status |
| --- | --- | --- |
| `order-service` | Orders API and order status | Available: create, get and list orders, and publish `OrderCreated` |
| `inventory-service` | Stock reservation and release | Planned |
| `payment-service` | Simulated payment processing | Planned |
| `notification-service` | Customer notifications | Planned |

Kafka will be added together with `inventory-service`.

## Tech stack

Java 25, Spring Boot 4.2, PostgreSQL 18, Apache Kafka 4, Flyway, OpenAPI, Docker Compose, JUnit, Testcontainers, ArchUnit and GitHub Actions.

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

3. Start the database, Kafka and the service:

   ```bash
   docker compose up -d --build --wait
   ```

4. Open <http://localhost:8080/actuator/health>. The response should contain `"status":"UP"`.

5. Open <http://localhost:8080/swagger-ui.html> to try the API. The examples use sample products that are loaded only by Docker Compose.

To stop everything, run `docker compose down`. Database and Kafka data are kept.

## API

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/v1/orders` | Creates an order |
| `GET` | `/api/v1/orders/{orderId}` | Returns an order with its items |
| `GET` | `/api/v1/orders?customerId={id}&page=0&size=20` | Lists the orders of a customer, newest first |

```bash
curl -i http://localhost:8080/api/v1/orders \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: my-first-order' \
  -d '{"customerId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
       "items": [{"productId": "11111111-1111-4111-8111-111111111111", "quantity": 2}]}'
```

- Prices come from the store's product table, never from the request.
- `Idempotency-Key` is optional. Repeating a request with the same key returns the original order.
- Errors use Problem Details ([RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)).

> **Warning:** the API has no authentication yet, so anyone who can reach it can read every order. Run it only on your machine.

## Events

Each new order generates an `OrderCreated` event in the `order.events` topic. If Kafka is unavailable, orders are still accepted and their events are sent when it returns. The [event contracts](.docs/events.md) are in Portuguese.

To see the events, run this command and press `Ctrl+C` to stop:

```bash
docker compose exec kafka opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server kafka:19092 --topic order.events --from-beginning
```

## Configuration

Set these variables in `.env`:

| Variable | Default | Description |
| --- | --- | --- |
| `ORDER_SERVICE_PORT` | `8080` | Port of `order-service` on your machine |
| `POSTGRES_PORT` | `5433` | Port of PostgreSQL on your machine |
| `KAFKA_PORT` | `9092` | Port of Kafka on your machine |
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
