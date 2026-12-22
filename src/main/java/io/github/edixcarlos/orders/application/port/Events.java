package io.github.edixcarlos.orders.application.port;

import io.github.edixcarlos.orders.domain.OrderPlaced;
import java.util.UUID;

public interface Events {
    /** Must run inside the caller's transaction. */
    void publish(OrderPlaced event);

    /** Returns false if the event was already processed. */
    boolean markProcessed(UUID eventId);
}
