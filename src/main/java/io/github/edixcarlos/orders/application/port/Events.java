package io.github.edixcarlos.orders.application.port;

import io.github.edixcarlos.orders.domain.OrderPlaced;
import java.util.UUID;

public interface Events {
    /** Joins the current transaction: the event exists only if the change commits. */
    void publish(OrderPlaced event);

    /** Returns false when this event was already handled. */
    boolean markProcessed(UUID eventId);
}
