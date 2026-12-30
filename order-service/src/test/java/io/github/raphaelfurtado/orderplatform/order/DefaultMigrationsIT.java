package io.github.raphaelfurtado.orderplatform.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.annotation.DirtiesContext;

@IntegrationTest
class DefaultMigrationsIT {

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private Flyway flyway;

    @Test
    @DisplayName("CA-24: the default configuration creates the tables without sample products")
    void shouldCreateTablesWithoutSampleProducts() {
        assertThat(jdbc.sql("SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'")
                .query(String.class).list())
                .contains("products", "orders", "order_items", "idempotency_keys");
        assertThat(jdbc.sql("SELECT count(*) FROM products").query(Long.class).single()).isZero();
    }

    @Test
    @DisplayName("003 CA-18: orders created before the outbox stay the same and generate no event")
    void shouldAddOutboxToDatabaseWithOrders() {
        UUID id = UUID.randomUUID();
        var upgrade = Flyway.configure().dataSource(flyway.getConfiguration().getDataSource())
                .schemas("upgrade").locations("classpath:db/migration");
        upgrade.target("1").load().migrate();
        jdbc.sql("INSERT INTO upgrade.orders VALUES (?, ?, 'CREATED', 41.00, '2026-12-30T10:15:30Z')")
                .params(id, UUID.randomUUID()).update();
        String before = jdbc.sql("SELECT o::text FROM upgrade.orders o").query(String.class).single();

        upgrade.target("latest").load().migrate();

        assertThat(jdbc.sql("SELECT o::text FROM upgrade.orders o").query(String.class).single()).isEqualTo(before);
        assertThat(jdbc.sql("SELECT count(*) FROM upgrade.outbox").query(Long.class).single()).isZero();
    }

    @Test
    @DirtiesContext // Leaves sample products in the database.
    @DisplayName("The default configuration accepts a database that already received the sample products")
    void shouldAcceptDatabaseWithSampleProducts() {
        Flyway.configure().configuration(flyway.getConfiguration())
                .locations("classpath:db/migration", "classpath:db/sample-data")
                .load().migrate();
        assertThat(jdbc.sql("SELECT count(*) FROM products").query(Long.class).single()).isPositive();

        // The same call the service makes when it starts.
        assertThat(flyway.migrate().success).isTrue();
    }
}
