package io.github.raphaelfurtado.orderplatform.order.application.port.in;

import io.github.raphaelfurtado.orderplatform.order.domain.Money;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderStatus;
import java.time.Instant;
import java.util.UUID;

public record OrderSummary(UUID id, OrderStatus status, Money total, Instant createdAt) {
}
