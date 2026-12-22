package io.github.edixcarlos.orders.adapter.kafka;

import io.github.edixcarlos.orders.application.port.Events;
import io.github.edixcarlos.orders.domain.OrderPlaced;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
class OutboxEvents implements Events {
    private final JdbcClient jdbc;
    private final JsonMapper json;

    OutboxEvents(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public void publish(OrderPlaced event) {
        jdbc.sql("INSERT INTO outbox (event_id, topic, message_key, payload) VALUES (?, ?, ?, ?)")
                .params(event.eventId(), Topics.ORDER_PLACED, event.orderId().toString(), json.writeValueAsString(event))
                .update();
    }

    @Override
    public boolean markProcessed(UUID eventId) {
        return jdbc.sql("INSERT INTO processed_event (event_id) VALUES (?) ON CONFLICT DO NOTHING")
                        .param(eventId)
                        .update()
                == 1;
    }
}
