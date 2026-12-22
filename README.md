# order-outbox-kafka

Order service with a transactional outbox, an idempotent Kafka consumer and hexagonal architecture.

Java 21, Spring Boot 4, Kafka, PostgreSQL.

## Flow

1. `POST /orders` inserts the order and an `outbox` row in the same transaction.
2. `OutboxRelay` polls the outbox and sends the events to `orders.placed`. If Kafka is down they stay in the table.
3. The consumer reserves stock and sets the order to `CONFIRMED` or `REJECTED`. Processed event ids are stored in `processed_event`, so redelivered events are skipped.
4. Messages that still fail after 3 retries go to `orders.placed-dlt`.

Packages are `domain`, `application` (use cases and ports) and `adapter` (web, persistence, kafka). `ArchitectureTest` checks the dependencies between them with ArchUnit.

## Run

Needs Java 21 and Docker.

```bash
docker compose up -d
./mvnw spring-boot:run

curl -i localhost:8080/orders -H 'content-type: application/json' -d '{"sku":"MONITOR","quantity":1}'
curl localhost:8080/orders/<id>
```

The seed data has 1 `MONITOR` and 10 `KEYBOARD`.

Tests: `./mvnw verify` (uses Testcontainers).

## Not included

- Cleanup of `outbox` and `processed_event`
- Ordering between different orders when several instances run the relay
- CDC. Polling adds up to 500 ms; Debezium would be the next step
