package io.github.raphaelfurtado.orderplatform.order.application.port.in;

import io.github.raphaelfurtado.orderplatform.order.domain.Order;

public interface CreateOrderUseCase {

    /**
     * Creates an order, or returns the original one when the same request is repeated with the same key.
     *
     * @throws UnknownProductException when a product doesn't exist
     * @throws IdempotencyConflictException when the key was used for a different request
     */
    Order create(CreateOrderCommand command);
}
