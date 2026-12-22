package io.github.edixcarlos.orders.application;

import io.github.edixcarlos.orders.application.port.Events;
import io.github.edixcarlos.orders.application.port.Orders;
import io.github.edixcarlos.orders.application.port.Stock;
import io.github.edixcarlos.orders.domain.Order;
import io.github.edixcarlos.orders.domain.OrderPlaced;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReserveStock {
    private final Orders orders;
    private final Stock stock;
    private final Events events;

    public ReserveStock(Orders orders, Stock stock, Events events) {
        this.orders = orders;
        this.stock = stock;
        this.events = events;
    }

    /** Safe to call twice: the event mark, the stock and the order commit together. */
    @Transactional
    public void handle(OrderPlaced event) {
        if (!events.markProcessed(event.eventId())) return;
        Order order = orders.find(event.orderId())
                .orElseThrow(() -> new IllegalArgumentException("Unknown order " + event.orderId()));
        orders.update(order.resolve(stock.reserve(order.sku(), order.quantity())));
    }
}
