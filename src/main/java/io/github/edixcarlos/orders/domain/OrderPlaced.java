package io.github.edixcarlos.orders.domain;

import java.util.UUID;

public record OrderPlaced(UUID eventId, UUID orderId) {

    public static OrderPlaced of(Order order) {
        return new OrderPlaced(UUID.randomUUID(), order.id());
    }
}
