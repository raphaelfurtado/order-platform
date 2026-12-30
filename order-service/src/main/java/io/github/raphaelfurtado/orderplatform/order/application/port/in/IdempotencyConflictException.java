package io.github.raphaelfurtado.orderplatform.order.application.port.in;

public class IdempotencyConflictException extends RuntimeException {

    public IdempotencyConflictException() {
        super("The idempotency key was already used for a different request");
    }
}
