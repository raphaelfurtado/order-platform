package io.github.raphaelfurtado.orderplatform.order.adapter.out.persistence;

import io.github.raphaelfurtado.orderplatform.order.application.port.in.OrderSummary;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.PageResult;
import io.github.raphaelfurtado.orderplatform.order.application.port.out.OrderRepository;
import io.github.raphaelfurtado.orderplatform.order.domain.Money;
import io.github.raphaelfurtado.orderplatform.order.domain.Order;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
class OrderPersistenceAdapter implements OrderRepository {

    private final OrderJpaRepository orders;
    private final EntityManager entityManager;

    OrderPersistenceAdapter(OrderJpaRepository orders, EntityManager entityManager) {
        this.orders = orders;
        this.entityManager = entityManager;
    }

    @Override
    public void add(Order order) {
        // The ID is already set, so Spring Data's save() would run an unnecessary SELECT first.
        entityManager.persist(OrderJpaEntity.from(order));
    }

    @Override
    public Optional<Order> findById(UUID orderId) {
        return orders.findById(orderId).map(OrderJpaEntity::toDomain);
    }

    @Override
    public PageResult<OrderSummary> findByCustomer(UUID customerId, int page, int size) {
        long total = orders.countByCustomerId(customerId);
        PageRequest pageRequest = PageRequest.of(page, size);

        // Also protects the query from an offset larger than JPA supports.
        List<OrderSummary> content = pageRequest.getOffset() >= total
                ? List.of()
                : orders.findByCustomerIdOrderByCreatedAtDescIdDesc(customerId, pageRequest).stream()
                        .map(row -> new OrderSummary(
                                row.getId(), row.getStatus(), new Money(row.getTotal()), row.getCreatedAt()))
                        .toList();
        return new PageResult<>(content, page, size, total);
    }
}
