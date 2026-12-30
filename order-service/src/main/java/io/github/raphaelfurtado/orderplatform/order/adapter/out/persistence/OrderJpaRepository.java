package io.github.raphaelfurtado.orderplatform.order.adapter.out.persistence;

import io.github.raphaelfurtado.orderplatform.order.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrderJpaRepository extends JpaRepository<OrderJpaEntity, UUID> {

    long countByCustomerId(UUID customerId);

    /** The ID breaks ties, so that pages never repeat or skip orders. */
    List<SummaryRow> findByCustomerIdOrderByCreatedAtDescIdDesc(UUID customerId, Pageable pageable);

    interface SummaryRow {

        UUID getId();

        OrderStatus getStatus();

        BigDecimal getTotal();

        Instant getCreatedAt();
    }
}
