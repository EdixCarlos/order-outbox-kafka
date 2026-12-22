package io.github.edixcarlos.orders.adapter.kafka;

import io.github.edixcarlos.orders.application.ReserveStock;
import io.github.edixcarlos.orders.domain.OrderPlaced;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
class OrderPlacedListener {
    private final ReserveStock reserveStock;
    private final JsonMapper json;

    OrderPlacedListener(ReserveStock reserveStock, JsonMapper json) {
        this.reserveStock = reserveStock;
        this.json = json;
    }

    @KafkaListener(topics = Topics.ORDER_PLACED, groupId = "stock")
    void on(String payload) {
        reserveStock.handle(json.readValue(payload, OrderPlaced.class));
    }
}
