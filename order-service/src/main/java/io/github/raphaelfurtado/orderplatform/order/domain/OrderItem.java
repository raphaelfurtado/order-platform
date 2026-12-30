package io.github.raphaelfurtado.orderplatform.order.domain;

import java.util.UUID;

/** A product in an order, with the name and price it had when the order was created. */
public record OrderItem(UUID productId, String productName, Money unitPrice, int quantity) {

    public static final int MAX_QUANTITY = 100;

    public OrderItem {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Quantity must be between 1 and " + MAX_QUANTITY);
        }
    }

    public Money subtotal() {
        return unitPrice.times(quantity);
    }
}
