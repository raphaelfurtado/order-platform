package io.github.raphaelfurtado.orderplatform.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OrderTest {

    private static final Instant NOW = Instant.parse("2026-12-30T10:15:30.123456789Z");

    @Test
    void shouldStartAsCreatedWithTheSumOfItsItems() {
        Order order = Order.create(
                UUID.randomUUID(), UUID.randomUUID(), List.of(item("10.50", 2), item("20.00", 1)), NOW);

        assertThat(order.status()).isEqualTo(OrderStatus.CREATED);
        assertThat(order.total()).isEqualTo(money("41.00"));
    }

    @Test
    void shouldKeepOnlyThePrecisionThatTheDatabaseStores() {
        Order order = Order.create(UUID.randomUUID(), UUID.randomUUID(), List.of(item("1.00", 1)), NOW);

        assertThat(order.createdAt()).isEqualTo(Instant.parse("2026-12-30T10:15:30.123456Z"));
    }

    @Test
    void shouldRejectOrderWithoutItems() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Order.create(UUID.randomUUID(), UUID.randomUUID(), List.of(), NOW));
    }

    @Test
    void shouldRejectOrderWithTooManyItems() {
        List<OrderItem> items = Collections.nCopies(51, item("1.00", 1));

        assertThatIllegalArgumentException()
                .isThrownBy(() -> Order.create(UUID.randomUUID(), UUID.randomUUID(), items, NOW));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 101})
    void shouldRejectQuantityOutsideTheLimits(int quantity) {
        assertThatIllegalArgumentException().isThrownBy(() -> item("1.00", quantity));
    }

    @Test
    void shouldTreatEqualAmountsAsTheSameMoney() {
        assertThat(money("10.5")).isEqualTo(money("10.50"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "1.001"})
    void shouldRejectInvalidAmount(String amount) {
        assertThatIllegalArgumentException().isThrownBy(() -> money(amount));
    }

    private static OrderItem item(String price, int quantity) {
        return new OrderItem(UUID.randomUUID(), "Product", money(price), quantity);
    }

    private static Money money(String amount) {
        return new Money(new BigDecimal(amount));
    }
}
