package io.github.edixcarlos.orders.domain;

import java.util.UUID;

public record Order(UUID id, String sku, int quantity, Status status) {

    public enum Status { PENDING, CONFIRMED, REJECTED }

    public Order {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive");
    }

    public static Order place(String sku, int quantity) {
        return new Order(UUID.randomUUID(), sku, quantity, Status.PENDING);
    }

    public Order resolve(boolean stockReserved) {
        if (status != Status.PENDING) throw new IllegalStateException("Order " + id + " is already " + status);
        return new Order(id, sku, quantity, stockReserved ? Status.CONFIRMED : Status.REJECTED);
    }
}
