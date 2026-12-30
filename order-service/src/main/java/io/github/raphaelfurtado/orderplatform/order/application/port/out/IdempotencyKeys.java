package io.github.raphaelfurtado.orderplatform.order.application.port.out;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyKeys {

    /**
     * Links the key to the order in the current transaction. If another transaction is using the same key,
     * waits for it to finish.
     *
     * @return empty when the key was free, or the ID of the order that already uses it
     */
    Optional<UUID> claim(String key, UUID orderId);
}
