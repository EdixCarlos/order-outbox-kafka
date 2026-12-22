package io.github.edixcarlos.orders.application.port;

public interface Stock {
    /** Takes the units if there are enough; otherwise changes nothing and returns false. */
    boolean reserve(String sku, int quantity);
}
