package io.github.raphaelfurtado.orderplatform.order.adapter.out.persistence;

import io.github.raphaelfurtado.orderplatform.order.domain.Money;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderItem;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.util.UUID;

@Embeddable
record OrderItemEmbeddable(UUID productId, String productName, BigDecimal unitPrice, int quantity) {

    static OrderItemEmbeddable from(OrderItem item) {
        return new OrderItemEmbeddable(
                item.productId(), item.productName(), item.unitPrice().amount(), item.quantity());
    }

    OrderItem toDomain() {
        return new OrderItem(productId, productName, new Money(unitPrice), quantity);
    }
}
