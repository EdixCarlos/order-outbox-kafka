package io.github.edixcarlos.orders.application.port;

import io.github.edixcarlos.orders.domain.Order;
import java.util.Optional;
import java.util.UUID;

public interface Orders {
    void add(Order order);

    void update(Order order);

    Optional<Order> find(UUID id);
}
