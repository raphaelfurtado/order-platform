package io.github.raphaelfurtado.orderplatform.order.application.port.out;

import io.github.raphaelfurtado.orderplatform.order.application.port.in.OrderSummary;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.PageResult;
import io.github.raphaelfurtado.orderplatform.order.domain.Order;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {

    void add(Order order);

    Optional<Order> findById(UUID orderId);

    PageResult<OrderSummary> findByCustomer(UUID customerId, int page, int size);
}
