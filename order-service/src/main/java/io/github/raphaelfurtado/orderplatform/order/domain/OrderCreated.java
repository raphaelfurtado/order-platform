package io.github.raphaelfurtado.orderplatform.order.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** An order was registered and its stock can be reserved. */
public record OrderCreated(UUID eventId, Instant occurredAt, UUID orderId, List<Item> items) {

    public OrderCreated {
        items = List.copyOf(items);
    }

    public static OrderCreated of(Order order, UUID eventId) {
        List<Item> items = order.items().stream()
                .map(item -> new Item(item.productId(), item.quantity()))
                .toList();
        return new OrderCreated(eventId, order.createdAt(), order.id(), items);
    }

    public record Item(UUID productId, int quantity) {
    }
}
