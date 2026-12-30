package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Orders of sample products, sent to the API. */
final class OrderRequests {

    static final String CUSTOMER = "7c9e6679-7425-40de-944b-e07fc1f90ae7";
    static final String MOUSE = "11111111-1111-4111-8111-111111111111";
    static final String CABLE = "33333333-3333-4333-8333-333333333333";

    private OrderRequests() {
    }

    /** Two mice and one cable. */
    static UUID create(MockMvcTester mvc) throws Exception {
        MvcTestResult result = post(mvc, UUID.randomUUID().toString(), MOUSE);
        assertThat(result).hasStatus(201);
        return UUID.fromString(JsonPath.read(result.getResponse().getContentAsString(), "$.id"));
    }

    static MvcTestResult post(MockMvcTester mvc, String key, String firstProduct) {
        return mvc.post().uri("/api/v1/orders").header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"customerId": "%s", "items": [{"productId": "%s", "quantity": 2},
                                                       {"productId": "%s", "quantity": 1}]}
                        """.formatted(CUSTOMER, firstProduct, CABLE))
                .exchange();
    }
}
