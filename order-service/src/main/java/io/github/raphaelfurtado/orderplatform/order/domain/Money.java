package io.github.raphaelfurtado.orderplatform.order.domain;

import java.math.BigDecimal;

/** An amount in Brazilian reais, the only currency of the store. */
public record Money(BigDecimal amount) {

    public static final String CURRENCY = "BRL";
    private static final int DECIMAL_PLACES = 2;

    public Money {
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Amount cannot be negative");
        }
        if (amount.stripTrailingZeros().scale() > DECIMAL_PLACES) {
            throw new IllegalArgumentException("Amount cannot have more than 2 decimal places");
        }
        // Same scale for every amount, because BigDecimal considers 10.5 and 10.50 different.
        amount = amount.setScale(DECIMAL_PLACES);
    }

    public Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    public Money times(int quantity) {
        return new Money(amount.multiply(BigDecimal.valueOf(quantity)));
    }
}
