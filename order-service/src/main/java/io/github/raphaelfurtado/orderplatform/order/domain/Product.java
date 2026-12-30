package io.github.raphaelfurtado.orderplatform.order.domain;

import java.util.UUID;

public record Product(UUID id, String name, Money price) {
}
