package io.github.raphaelfurtado.orderplatform.order.adapter.in.web;

import io.github.raphaelfurtado.orderplatform.order.application.port.in.CreateOrderCommand;
import io.github.raphaelfurtado.orderplatform.order.domain.Order;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

record CreateOrderRequest(
        @NotNull @Schema(example = "7c9e6679-7425-40de-944b-e07fc1f90ae7") UUID customerId,
        @NotEmpty @Size(max = Order.MAX_ITEMS) @UniqueProducts List<@NotNull @Valid OrderItemRequest> items) {

    CreateOrderCommand toCommand(String idempotencyKey) {
        return new CreateOrderCommand(
                customerId,
                items.stream().map(i -> new CreateOrderCommand.Line(i.productId(), i.quantity())).toList(),
                Optional.ofNullable(idempotencyKey));
    }
}
