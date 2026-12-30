package io.github.raphaelfurtado.orderplatform.order.adapter.out.persistence;

import io.github.raphaelfurtado.orderplatform.order.application.port.out.IdempotencyKeys;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class IdempotencyKeyPersistenceAdapter implements IdempotencyKeys {

    private final JdbcClient jdbc;

    IdempotencyKeyPersistenceAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<UUID> claim(String key, UUID orderId) {
        // PostgreSQL makes a second insert of the same key wait until the first transaction ends.
        int inserted = jdbc.sql("""
                        INSERT INTO idempotency_keys (idempotency_key, order_id)
                        VALUES (:key, :orderId)
                        ON CONFLICT (idempotency_key) DO NOTHING
                        """)
                .param("key", key)
                .param("orderId", orderId)
                .update();
        if (inserted == 1) {
            return Optional.empty();
        }
        return Optional.of(jdbc.sql("SELECT order_id FROM idempotency_keys WHERE idempotency_key = :key")
                .param("key", key)
                .query(UUID.class)
                .single());
    }
}
