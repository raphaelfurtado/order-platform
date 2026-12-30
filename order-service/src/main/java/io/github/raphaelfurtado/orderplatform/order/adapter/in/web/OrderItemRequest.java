package io.github.raphaelfurtado.orderplatform.order.adapter.in.web;

import io.github.raphaelfurtado.orderplatform.order.domain.OrderItem;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

record OrderItemRequest(
        @NotNull @Schema(example = "11111111-1111-4111-8111-111111111111") UUID productId,
        @NotNull @Min(1) @Max(OrderItem.MAX_QUANTITY) @Schema(example = "2") Integer quantity) {
}
