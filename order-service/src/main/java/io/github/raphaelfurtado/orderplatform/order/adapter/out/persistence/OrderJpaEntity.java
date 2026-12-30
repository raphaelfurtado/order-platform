package io.github.raphaelfurtado.orderplatform.order.adapter.out.persistence;

import io.github.raphaelfurtado.orderplatform.order.domain.Order;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
class OrderJpaEntity {

    @Id
    private UUID id;

    private UUID customerId;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    /** Stored so that lists don't need to read the items. */
    private BigDecimal total;

    private Instant createdAt;

    @ElementCollection
    @CollectionTable(name = "order_items", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "position")
    private List<OrderItemEmbeddable> items = new ArrayList<>();

    protected OrderJpaEntity() {
    }

    static OrderJpaEntity from(Order order) {
        var entity = new OrderJpaEntity();
        entity.id = order.id();
        entity.customerId = order.customerId();
        entity.status = order.status();
        entity.total = order.total().amount();
        entity.createdAt = order.createdAt();
        order.items().stream().map(OrderItemEmbeddable::from).forEach(entity.items::add);
        return entity;
    }

    Order toDomain() {
        return Order.restore(
                id, customerId, status, items.stream().map(OrderItemEmbeddable::toDomain).toList(), createdAt);
    }
}
