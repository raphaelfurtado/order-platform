package io.github.raphaelfurtado.orderplatform.order.adapter.in.web;

import io.github.raphaelfurtado.orderplatform.order.domain.Order;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderItem;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

record OrderResponse(
        UUID id, UUID customerId, OrderStatus status, List<Item> items, MoneyResponse total, Instant createdAt) {

    static OrderResponse from(Order order) {
        return new OrderResponse(
                order.id(),
                order.customerId(),
                order.status(),
                order.items().stream().map(Item::from).toList(),
                MoneyResponse.from(order.total()),
                order.createdAt());
    }

    record Item(UUID productId, String productName, MoneyResponse unitPrice, int quantity, MoneyResponse subtotal) {

        static Item from(OrderItem item) {
            return new Item(
                    item.productId(),
                    item.productName(),
                    MoneyResponse.from(item.unitPrice()),
                    item.quantity(),
                    MoneyResponse.from(item.subtotal()));
        }
    }
}
