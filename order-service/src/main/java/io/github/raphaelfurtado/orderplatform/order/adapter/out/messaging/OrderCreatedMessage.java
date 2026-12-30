package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import io.github.raphaelfurtado.orderplatform.order.domain.OrderCreated;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** JSON contract documented in .docs/events.md. An incompatible change needs a new version. */
record OrderCreatedMessage(
        UUID eventId, String eventType, int eventVersion, Instant occurredAt, UUID orderId, List<Item> items) {

    static final String TYPE = "OrderCreated";
    private static final int VERSION = 1;

    record Item(UUID productId, int quantity) {
    }

    static OrderCreatedMessage from(OrderCreated event) {
        List<Item> items = event.items().stream()
                .map(item -> new Item(item.productId(), item.quantity()))
                .toList();
        return new OrderCreatedMessage(
                event.eventId(), TYPE, VERSION, event.occurredAt(), event.orderId(), items);
    }
}
