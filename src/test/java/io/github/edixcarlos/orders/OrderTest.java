package io.github.edixcarlos.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.edixcarlos.orders.domain.Order;
import org.junit.jupiter.api.Test;

class OrderTest {
    @Test
    void stockDecidesTheResult() {
        assertThat(Order.place("KEYBOARD", 1).resolve(true).status()).isEqualTo(Order.Status.CONFIRMED);
        assertThat(Order.place("KEYBOARD", 1).resolve(false).status()).isEqualTo(Order.Status.REJECTED);
    }

    @Test
    void anOrderIsResolvedOnce() {
        Order confirmed = Order.place("KEYBOARD", 1).resolve(true);
        assertThatThrownBy(() -> confirmed.resolve(false)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void quantityMustBePositive() {
        assertThatThrownBy(() -> Order.place("KEYBOARD", 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
