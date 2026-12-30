package io.github.raphaelfurtado.orderplatform.order.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Order {

    public static final int MAX_ITEMS = 50;

    private final UUID id;
    private final UUID customerId;
    private final OrderStatus status;
    private final List<OrderItem> items;
    private final Instant createdAt;

    private Order(UUID id, UUID customerId, OrderStatus status, List<OrderItem> items, Instant createdAt) {
        if (items.isEmpty() || items.size() > MAX_ITEMS) {
            throw new IllegalArgumentException("An order must have between 1 and " + MAX_ITEMS + " items");
        }
        this.id = Objects.requireNonNull(id);
        this.customerId = Objects.requireNonNull(customerId);
        this.status = Objects.requireNonNull(status);
        this.items = List.copyOf(items);
        // PostgreSQL stores microseconds. Keeping more would make a new order differ from the stored one.
        this.createdAt = createdAt.truncatedTo(ChronoUnit.MICROS);
    }

    public static Order create(UUID id, UUID customerId, List<OrderItem> items, Instant now) {
        return new Order(id, customerId, OrderStatus.CREATED, items, now);
    }

    /** Rebuilds an order that was already stored. */
    public static Order restore(
            UUID id, UUID customerId, OrderStatus status, List<OrderItem> items, Instant createdAt) {
        return new Order(id, customerId, status, items, createdAt);
    }

    public Money total() {
        return items.stream().map(OrderItem::subtotal).reduce(Money::plus).orElseThrow();
    }

    public UUID id() {
        return id;
    }

    public UUID customerId() {
        return customerId;
    }

    public OrderStatus status() {
        return status;
    }

    public List<OrderItem> items() {
        return items;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
