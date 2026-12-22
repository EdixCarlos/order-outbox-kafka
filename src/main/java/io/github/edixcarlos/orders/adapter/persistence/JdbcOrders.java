package io.github.edixcarlos.orders.adapter.persistence;

import io.github.edixcarlos.orders.application.port.Orders;
import io.github.edixcarlos.orders.domain.Order;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcOrders implements Orders {
    private final JdbcClient jdbc;

    JdbcOrders(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(Order order) {
        jdbc.sql("INSERT INTO orders (id, sku, quantity, status) VALUES (?, ?, ?, ?)")
                .params(order.id(), order.sku(), order.quantity(), order.status().name())
                .update();
    }

    @Override
    public void update(Order order) {
        jdbc.sql("UPDATE orders SET status = ? WHERE id = ?").params(order.status().name(), order.id()).update();
    }

    @Override
    public Optional<Order> find(UUID id) {
        return jdbc.sql("SELECT id, sku, quantity, status FROM orders WHERE id = ?")
                .param(id)
                .query((row, n) -> new Order(
                        row.getObject("id", UUID.class),
                        row.getString("sku"),
                        row.getInt("quantity"),
                        Order.Status.valueOf(row.getString("status"))))
                .optional();
    }
}
