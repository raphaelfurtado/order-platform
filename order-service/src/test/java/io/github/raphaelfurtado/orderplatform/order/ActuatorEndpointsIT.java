package io.github.raphaelfurtado.orderplatform.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest(properties = "ORDER_DB_PASSWORD=unused-in-tests")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ActuatorEndpointsIT {

    @Autowired
    private MockMvcTester mvc;

    @Test
    @DisplayName("CA-04: health is UP when PostgreSQL is available")
    void shouldReportUpWhenDatabaseIsAvailable() {
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("UP");
    }

    @Test
    @DisplayName("CA-08: other actuator endpoints are not exposed")
    void shouldNotExposeEnvironment() {
        assertThat(mvc.get().uri("/actuator/env")).hasStatus(404);
    }
}
