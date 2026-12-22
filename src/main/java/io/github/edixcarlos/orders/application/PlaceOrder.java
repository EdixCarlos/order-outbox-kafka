package io.github.edixcarlos.orders.application;

import io.github.edixcarlos.orders.application.port.Events;
import io.github.edixcarlos.orders.application.port.Orders;
import io.github.edixcarlos.orders.domain.Order;
import io.github.edixcarlos.orders.domain.OrderPlaced;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlaceOrder {
    private final Orders orders;
    private final Events events;

    public PlaceOrder(Orders orders, Events events) {
        this.orders = orders;
        this.events = events;
    }

    @Transactional
    public Order place(String sku, int quantity) {
        Order order = Order.place(sku, quantity);
        orders.add(order);
        events.publish(OrderPlaced.of(order));
        return order;
    }
}
