package io.github.edixcarlos.orders.adapter.web;

import io.github.edixcarlos.orders.application.PlaceOrder;
import io.github.edixcarlos.orders.application.port.Orders;
import io.github.edixcarlos.orders.domain.Order;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
class OrderController {
    record PlaceOrderRequest(@NotBlank String sku, @Positive int quantity) {}

    private final PlaceOrder placeOrder;
    private final Orders orders;

    OrderController(PlaceOrder placeOrder, Orders orders) {
        this.placeOrder = placeOrder;
        this.orders = orders;
    }

    /** 202: the order is stored, but stock is decided later by the consumer. */
    @PostMapping
    ResponseEntity<Order> place(@Valid @RequestBody PlaceOrderRequest request) {
        Order order = placeOrder.place(request.sku(), request.quantity());
        return ResponseEntity.accepted().location(URI.create("/orders/" + order.id())).body(order);
    }

    @GetMapping("/{id}")
    ResponseEntity<Order> find(@PathVariable UUID id) {
        return ResponseEntity.of(orders.find(id));
    }
}
