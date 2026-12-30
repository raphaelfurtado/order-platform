package io.github.raphaelfurtado.orderplatform.order.application.service;

import io.github.raphaelfurtado.orderplatform.order.application.port.in.GetOrderUseCase;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.ListOrdersUseCase;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.OrderSummary;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.PageResult;
import io.github.raphaelfurtado.orderplatform.order.application.port.out.OrderRepository;
import io.github.raphaelfurtado.orderplatform.order.domain.Order;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class OrderQueryService implements GetOrderUseCase, ListOrdersUseCase {

    private final OrderRepository orders;

    OrderQueryService(OrderRepository orders) {
        this.orders = orders;
    }

    @Override
    public Optional<Order> findById(UUID orderId) {
        return orders.findById(orderId);
    }

    @Override
    public PageResult<OrderSummary> listByCustomer(UUID customerId, int page, int size) {
        return orders.findByCustomer(customerId, page, size);
    }
}
