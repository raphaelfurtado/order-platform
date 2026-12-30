package io.github.raphaelfurtado.orderplatform.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetAddress;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.server.autoconfigure.ServerProperties;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@IntegrationTest
class ActuatorEndpointsIT {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private ServerProperties server;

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

    @Test
    @DisplayName("By default, only this machine can connect to the service")
    void shouldListenOnlyOnThisMachine() {
        assertThat(server.getAddress()).isNotNull().matches(InetAddress::isLoopbackAddress);
    }
}
