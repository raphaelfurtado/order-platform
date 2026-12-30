package io.github.raphaelfurtado.orderplatform.order.application.port.in;

import java.util.List;

public class UnknownProductException extends RuntimeException {

    private final transient List<Integer> linePositions;

    /** @param linePositions zero-based positions of the lines whose product doesn't exist */
    public UnknownProductException(List<Integer> linePositions) {
        super("Unknown product in lines " + linePositions);
        this.linePositions = List.copyOf(linePositions);
    }

    public List<Integer> linePositions() {
        return linePositions;
    }
}
