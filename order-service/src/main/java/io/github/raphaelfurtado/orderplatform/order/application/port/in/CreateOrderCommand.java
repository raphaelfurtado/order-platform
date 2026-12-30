package io.github.raphaelfurtado.orderplatform.order.application.port.in;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record CreateOrderCommand(UUID customerId, List<Line> lines, Optional<String> idempotencyKey) {

    public CreateOrderCommand {
        lines = List.copyOf(lines);
    }

    public record Line(UUID productId, int quantity) {
    }
}
