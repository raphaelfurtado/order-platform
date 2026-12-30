package io.github.raphaelfurtado.orderplatform.order.application.port.in;

import java.util.UUID;

public interface ListOrdersUseCase {

    /** Lists the orders of a customer, newest first. */
    PageResult<OrderSummary> listByCustomer(UUID customerId, int page, int size);
}
