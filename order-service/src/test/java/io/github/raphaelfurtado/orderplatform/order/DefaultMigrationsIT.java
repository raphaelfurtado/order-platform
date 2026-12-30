package io.github.raphaelfurtado.orderplatform.order;

import static org.assertj.core.api.Assertions.assertThat;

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
