package io.github.raphaelfurtado.orderplatform.order.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.raphaelfurtado.orderplatform.order.application.port.in.CreateOrderUseCase;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.GetOrderUseCase;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.ListOrdersUseCase;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    private static final String ORDERS = "/api/v1/orders";

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private CreateOrderUseCase createOrder;

    @MockitoBean
    private GetOrderUseCase getOrder;

    @MockitoBean
    private ListOrdersUseCase listOrders;

    @Test
    @DisplayName("CA-05: empty item list")
    void shouldRejectOrderWithoutItems() {
        assertInvalidFields(post(body("")), "items");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 101})
    @DisplayName("CA-06: quantity outside the limits")
    void shouldRejectQuantityOutsideTheLimits(int quantity) {
        assertInvalidFields(post(body(item(UUID.randomUUID(), quantity))), "items[0].quantity");
    }

    @Test
    @DisplayName("CA-07: more than 50 items")
    void shouldRejectTooManyItems() {
        String items = IntStream.range(0, 51).mapToObj(i -> item(UUID.randomUUID(), 1))
                .collect(Collectors.joining(","));

        assertInvalidFields(post(body(items)), "items");
    }

    @Test
    @DisplayName("CA-09: repeated product")
    void shouldRejectRepeatedProduct() {
        UUID product = UUID.randomUUID();

        assertInvalidFields(post(body(item(product, 1) + "," + item(product, 2))), "items");
    }

    @Test
    @DisplayName("CA-10: missing customer")
    void shouldRejectOrderWithoutCustomer() {
        assertInvalidFields(post("{\"items\": [%s]}".formatted(item(UUID.randomUUID(), 1))), "customerId");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"customerId\": ", "", "[]"})
    @DisplayName("CA-11: malformed JSON doesn't expose internal details")
    void shouldRejectMalformedJson(String json) {
        MvcTestResult result = post(json);

        assertProblem(result, 400);
        assertThat(result).bodyText().doesNotContain("Exception", "java", "jackson", "trace", "orderplatform");
    }

    @ParameterizedTest
    @MethodSource("invalidKeys")
    @DisplayName("CA-17: invalid idempotency key")
    void shouldRejectInvalidIdempotencyKey(String key) {
        MvcTestResult result = mvc.post().uri(ORDERS).header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON).content(body(item(UUID.randomUUID(), 1))).exchange();

        assertInvalidFields(result, "Idempotency-Key");
    }

    static String[] invalidKeys() {
        return new String[] {"", "   ", "k".repeat(101)};
    }

    @Test
    @DisplayName("CA-18: unknown order")
    void shouldReturnNotFoundForUnknownOrder() {
        when(getOrder.findById(any())).thenReturn(Optional.empty());

        assertProblem(mvc.get().uri(ORDERS + "/" + UUID.randomUUID()).exchange(), 404);
    }

    @Test
    @DisplayName("CA-19: order ID that is not a UUID")
    void shouldRejectInvalidOrderId() {
        assertInvalidFields(mvc.get().uri(ORDERS + "/abc").exchange(), "orderId");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?customerId=abc", "?customerId="})
    @DisplayName("CA-22: list without a valid customer")
    void shouldRejectListWithoutValidCustomer(String query) {
        assertInvalidFields(mvc.get().uri(ORDERS + query).exchange(), "customerId");
    }

    @ParameterizedTest
    @ValueSource(strings = {"size=101", "size=0", "page=-1"})
    @DisplayName("CA-23: page or size outside the limits")
    void shouldRejectInvalidPagination(String parameter) {
        MvcTestResult result =
                mvc.get().uri(ORDERS + "?customerId=" + UUID.randomUUID() + "&" + parameter).exchange();

        assertInvalidFields(result, parameter.substring(0, 4));
    }

    @Test
    @DisplayName("CA-28: every invalid field is reported")
    void shouldReportEveryInvalidField() {
        assertInvalidFields(post("{\"items\": [%s]}".formatted(item(UUID.randomUUID(), 0))),
                "customerId", "items[0].quantity");
    }

    @Test
    @DisplayName("CA-34: fractional quantity")
    void shouldRejectFractionalQuantity() {
        assertInvalidFields(post(body("{\"productId\": \"%s\", \"quantity\": 1.5}".formatted(UUID.randomUUID()))),
                "items[0].quantity");
    }

    @ParameterizedTest
    @ValueSource(strings = {"99999999999", "-99999999999", "99999999999999999999"})
    @DisplayName("CA-06: quantity too large for an integer")
    void shouldRejectQuantityTooLargeForAnInteger(String quantity) {
        String item = "{\"productId\": \"%s\", \"quantity\": %s}".formatted(UUID.randomUUID(), quantity);

        assertInvalidFields(post(body(item)), "items[0].quantity");
        verifyNoInteractions(createOrder);
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "{\"quantity\": 1}", "{\"productId\": \"abc\", \"quantity\": 1}"})
    void shouldRejectItemWithoutValidProduct(String item) {
        assertProblem(post(body(item)), 400);
        verifyNoInteractions(createOrder);
    }

    @Test
    @DisplayName("An unexpected error doesn't expose internal details")
    void shouldHideDetailsOfUnexpectedErrors() {
        when(getOrder.findById(any())).thenThrow(new IllegalStateException("SELECT secret FROM orders"));

        MvcTestResult result = mvc.get().uri(ORDERS + "/" + UUID.randomUUID()).exchange();

        assertProblem(result, 500);
        assertThat(result).bodyText().contains("Unexpected error")
                .doesNotContain("SELECT", "secret", "IllegalState", "trace");
    }

    private MvcTestResult post(String json) {
        return mvc.post().uri(ORDERS).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private void assertInvalidFields(MvcTestResult result, String... fields) {
        assertProblem(result, 400);
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray()
                .containsExactlyInAnyOrder((Object[]) fields);
        verifyNoInteractions(createOrder, getOrder, listOrders);
    }

    private static void assertProblem(MvcTestResult result, int status) {
        assertThat(result).hasStatus(status).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }

    private static String body(String items) {
        return "{\"customerId\": \"%s\", \"items\": [%s]}".formatted(UUID.randomUUID(), items);
    }

    private static String item(UUID productId, int quantity) {
        return "{\"productId\": \"%s\", \"quantity\": %d}".formatted(productId, quantity);
    }
}
