package io.github.edixcarlos.orders;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import io.github.edixcarlos.orders.application.PlaceOrder;
import io.github.edixcarlos.orders.application.port.Orders;
import io.github.edixcarlos.orders.domain.Order;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Real PostgreSQL and Kafka: the guarantees being tested live in them, not in our code. */
@SpringBootTest
@Import(OrderFlowTest.Containers.class)
class OrderFlowTest {
    @TestConfiguration(proxyBeanMethods = false)
    static class Containers {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }

        @Bean
        @ServiceConnection
        KafkaContainer kafka() {
            return new KafkaContainer("apache/kafka-native:4.1.0");
        }
    }

    @Autowired PlaceOrder placeOrder;
    @Autowired Orders orders;
    @Autowired JdbcClient jdbc;
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired ConsumerFactory<String, String> consumers;
    @Autowired TransactionTemplate transaction;

    @BeforeEach
    void resetStock() {
        jdbc.sql("UPDATE stock SET available = 10 WHERE sku = 'KEYBOARD'").update();
    }

    @Test
    void confirmsWhileThereIsStockAndNeverOversells() {
        List<Order> placed = IntStream.range(0, 15).mapToObj(i -> placeOrder.place("KEYBOARD", 1)).toList();

        await().atMost(30, SECONDS).untilAsserted(() ->
                assertThat(placed).extracting(order -> status(order.id())).doesNotContain(Order.Status.PENDING));

        assertThat(placed).filteredOn(order -> status(order.id()) == Order.Status.CONFIRMED).hasSize(10);
        assertThat(available()).isZero();
    }

    @Test
    void aRedeliveredEventReservesStockOnce() {
        Order order = placeOrder.place("KEYBOARD", 2);
        await().atMost(30, SECONDS).until(() -> status(order.id()) == Order.Status.CONFIRMED);

        String payload = jdbc.sql("SELECT payload FROM outbox WHERE message_key = ?")
                .param(order.id().toString()).query(String.class).single();
        kafka.send("orders.placed", order.id().toString(), payload).join();
        // Same key, same partition: once this later order is done, the duplicate was already consumed.
        UUID marker = placeWithKey(order.id().toString());
        await().atMost(30, SECONDS).until(() -> status(marker) == Order.Status.CONFIRMED);

        assertThat(available()).isEqualTo(7);
    }

    @Test
    void aRolledBackOrderLeavesNoEvent() {
        long before = outboxSize();
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            placeOrder.place("KEYBOARD", 1);
            throw new IllegalStateException("something failed after placing the order");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(outboxSize()).isEqualTo(before);
    }

    @Test
    void aMessageThatCannotBeReadGoesToTheDeadLetterTopic() {
        String key = UUID.randomUUID().toString();
        kafka.send("orders.placed", key, "not json").join();

        try (var consumer = consumers.createConsumer("dead-letter-test", "test")) {
            consumer.subscribe(List.of("orders.placed-dlt"));
            await().atMost(30, SECONDS).until(() -> {
                for (ConsumerRecord<String, String> dead : consumer.poll(Duration.ofMillis(200))) {
                    if (key.equals(dead.key())) return true;
                }
                return false;
            });
        }
    }

    /** Places an order of one unit whose event travels with the given Kafka key. */
    private UUID placeWithKey(String key) {
        Order order = Order.place("KEYBOARD", 1);
        orders.add(order);
        String payload = "{\"eventId\":\"%s\",\"orderId\":\"%s\"}".formatted(UUID.randomUUID(), order.id());
        kafka.send("orders.placed", key, payload).join();
        return order.id();
    }

    private Order.Status status(UUID id) {
        return orders.find(id).orElseThrow().status();
    }

    private int available() {
        return jdbc.sql("SELECT available FROM stock WHERE sku = 'KEYBOARD'").query(Integer.class).single();
    }

    private long outboxSize() {
        return jdbc.sql("SELECT count(*) FROM outbox").query(Long.class).single();
    }
}
