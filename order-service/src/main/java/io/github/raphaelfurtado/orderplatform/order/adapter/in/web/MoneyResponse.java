package io.github.raphaelfurtado.orderplatform.order.adapter.in.web;

import io.github.raphaelfurtado.orderplatform.order.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;

/** The amount is a string, so that clients don't lose precision by reading it as a floating-point number. */
record MoneyResponse(@Schema(example = "179.80") String amount, @Schema(example = "BRL") String currency) {

    static MoneyResponse from(Money money) {
        return new MoneyResponse(money.amount().toPlainString(), Money.CURRENCY);
    }
}
