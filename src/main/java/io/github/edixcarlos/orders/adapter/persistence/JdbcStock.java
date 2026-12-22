package io.github.edixcarlos.orders.adapter.persistence;

import io.github.edixcarlos.orders.application.port.Stock;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcStock implements Stock {
    private final JdbcClient jdbc;

    JdbcStock(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Check and change in one statement, so two consumers cannot sell the same unit. */
    @Override
    public boolean reserve(String sku, int quantity) {
        return jdbc.sql("UPDATE stock SET available = available - :quantity WHERE sku = :sku AND available >= :quantity")
                        .param("sku", sku)
                        .param("quantity", quantity)
                        .update()
                == 1;
    }
}
