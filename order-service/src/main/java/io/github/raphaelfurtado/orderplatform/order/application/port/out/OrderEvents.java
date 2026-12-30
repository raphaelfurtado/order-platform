package io.github.raphaelfurtado.orderplatform.order.application.port.out;

import io.github.raphaelfurtado.orderplatform.order.domain.OrderCreated;

public interface OrderEvents {

    /** Stores the event in the current transaction. It is delivered to the other services after the commit. */
    void add(OrderCreated event);
}
