package io.github.raphaelfurtado.orderplatform.order.application.port.in;

import java.util.List;

public record PageResult<T>(List<T> content, int page, int size, long totalElements) {

    public PageResult {
        content = List.copyOf(content);
    }

    public long totalPages() {
        return Math.ceilDiv(totalElements, size);
    }
}
