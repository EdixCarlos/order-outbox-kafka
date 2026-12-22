# order-outbox-kafka

An order service that never loses an event and never sells the same unit twice, even when Kafka is down or delivers a message again.

Java 21, Spring Boot 4, Kafka, PostgreSQL.

## The problem

Saving an order and sending an event are two systems. If the process dies between them, the order exists and nobody hears about it. And Kafka may deliver the same event twice, which would take stock twice.

## How it works

1. `POST /orders` saves the order and its event in **one database transaction** (the outbox).
2. A relay reads the outbox and sends to Kafka. If Kafka is down, events wait in the table.
3. The consumer marks the event as processed, takes the stock and resolves the order, again in **one transaction**. A repeated event changes nothing.
4. A message that cannot be processed goes to `orders.placed-dlt`, so it does not block the others.

## Structure

```
domain        plain Java, no framework
application   use cases and the ports they need
adapter       web, persistence, kafka
```

`ArchitectureTest` fails the build if a dependency points outwards. The use cases do import Spring's `@Service` and `@Transactional`; wrapping them would add code without adding protection.

## Run it

Needs Java 21 and Docker.

```bash
docker compose up -d
./mvnw spring-boot:run

curl -i localhost:8080/orders -H 'content-type: application/json' -d '{"sku":"MONITOR","quantity":1}'
curl localhost:8080/orders/<id>   # CONFIRMED; there is one monitor, so the next order is REJECTED
```

Tests start their own PostgreSQL and Kafka: `./mvnw verify`.

## Limits

- Polling adds up to 500 ms of delay. Change data capture (Debezium) would remove it, at the cost of one more system to operate.
- With several instances, events of different orders may be sent out of order. Each order has one event, so it does not matter here.
- `outbox` and `processed_event` grow forever; a real service needs a cleanup job.
