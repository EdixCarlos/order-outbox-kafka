package io.github.edixcarlos.orders.application.port;

public interface Stock {
    /** Returns false if there is not enough stock. */
    boolean reserve(String sku, int quantity);
}
