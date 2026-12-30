package io.github.raphaelfurtado.orderplatform.order.application.port.in;

import io.github.raphaelfurtado.orderplatform.order.domain.Order;
import java.util.Optional;
import java.util.UUID;

public interface GetOrderUseCase {

    Optional<Order> findById(UUID orderId);
}
