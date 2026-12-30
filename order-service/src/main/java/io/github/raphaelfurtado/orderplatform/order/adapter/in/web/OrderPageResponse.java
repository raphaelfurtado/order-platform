package io.github.raphaelfurtado.orderplatform.order.adapter.in.web;

import io.github.raphaelfurtado.orderplatform.order.application.port.in.OrderSummary;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.PageResult;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

record OrderPageResponse(List<Summary> content, int page, int size, long totalElements, long totalPages) {

    static OrderPageResponse from(PageResult<OrderSummary> result) {
        return new OrderPageResponse(
                result.content().stream().map(Summary::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    record Summary(UUID id, OrderStatus status, MoneyResponse total, Instant createdAt) {

        static Summary from(OrderSummary order) {
            return new Summary(order.id(), order.status(), MoneyResponse.from(order.total()), order.createdAt());
        }
    }
}
