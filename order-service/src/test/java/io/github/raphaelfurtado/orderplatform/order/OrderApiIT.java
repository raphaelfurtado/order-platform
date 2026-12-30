package io.github.raphaelfurtado.orderplatform.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@IntegrationTest
@TestPropertySource(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/sample-data")
@ExtendWith(OutputCaptureExtension.class)
class OrderApiIT {

    private static final String ORDERS = "/api/v1/orders";
    private static final UUID CUSTOMER = UUID.randomUUID();

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    private UUID mouse;
    private UUID cable;

    @BeforeEach
    void prepareData() {
        jdbc.sql("TRUNCATE idempotency_keys, order_items, orders").update();
        mouse = insertProduct("10.50");
        cable = insertProduct("20.00");
    }

    @Test
    @DisplayName("CA-01: creates an order with the calculated total")
    void shouldCreateOrder() {
        MvcTestResult result = post(null, body(CUSTOMER, item(mouse, 2), item(cable, 1)));

        assertThat(result).hasStatus(201);
        assertThat(text(result, "$.status")).isEqualTo("CREATED");
        assertThat(text(result, "$.total.amount")).isEqualTo("41.00");
        assertThat(text(result, "$.total.currency")).isEqualTo("BRL");
        assertThat(text(result, "$.items[0].subtotal.amount")).isEqualTo("21.00");
    }

    @Test
    @DisplayName("CA-02: the Location header leads to the same order")
    void shouldReturnTheSameOrderFromItsLocation() throws Exception {
        MvcTestResult created = post(null, body(CUSTOMER, item(mouse, 2), item(cable, 1)));

        MvcTestResult found = mvc.get().uri(created.getResponse().getHeader("Location")).exchange();

        assertThat(found).hasStatusOk().bodyText().isEqualTo(created.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("CA-03: prices sent by the client are ignored")
    void shouldIgnorePricesFromTheRequest() {
        String json = """
                {"customerId": "%s", "total": 0.01, "status": "PAID",
                 "items": [{"productId": "%s", "quantity": 1, "unitPrice": 0.01, "productName": "x"}]}
                """.formatted(CUSTOMER, mouse);

        MvcTestResult result = post(null, json);

        assertThat(result).hasStatus(201);
        assertThat(text(result, "$.total.amount")).isEqualTo("10.50");
        assertThat(text(result, "$.status")).isEqualTo("CREATED");
    }

    @Test
    @DisplayName("CA-04: a price change doesn't affect existing orders")
    void shouldKeepTheOriginalPrice() {
        String id = createOrder(CUSTOMER, item(mouse, 2));

        jdbc.sql("UPDATE products SET price = 99.99 WHERE id = ?").param(mouse).update();

        MvcTestResult found = mvc.get().uri(ORDERS + "/" + id).exchange();
        assertThat(text(found, "$.items[0].unitPrice.amount")).isEqualTo("10.50");
        assertThat(text(found, "$.total.amount")).isEqualTo("21.00");
    }

    @Test
    @DisplayName("CA-08: unknown product")
    void shouldRejectUnknownProduct() {
        MvcTestResult result = post(null, body(CUSTOMER, item(UUID.randomUUID(), 1)));

        assertThat(result).hasStatus(400);
        assertThat(text(result, "$.errors[0].field")).isEqualTo("items[0].productId");
    }

    @Test
    @DisplayName("CA-12: a rejected order stores nothing")
    void shouldStoreNothingWhenRejected() {
        assertThat(post(null, body(CUSTOMER, item(mouse, 1), item(UUID.randomUUID(), 1)))).hasStatus(400);

        assertThat(count("orders")).isZero();
        assertThat(count("order_items")).isZero();
    }

    @Test
    @DisplayName("CA-13: repeating a request returns the original order")
    void shouldReturnOriginalOrderWhenRepeated() {
        String json = body(CUSTOMER, item(mouse, 1));
        MvcTestResult first = post("key-1", json);

        MvcTestResult second = post("key-1", json);

        assertThat(second).hasStatus(201);
        assertThat(text(second, "$.id")).isEqualTo(text(first, "$.id"));
        assertThat(count("orders")).isEqualTo(1);
    }

    @Test
    @DisplayName("CA-14: a key can't be reused for another request")
    void shouldRejectKeyWithOtherContent() {
        post("key-1", body(CUSTOMER, item(mouse, 1)));

        assertThat(post("key-1", body(CUSTOMER, item(mouse, 2)))).hasStatus(409)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(count("orders")).isEqualTo(1);
    }

    @Test
    @DisplayName("CA-15: simultaneous repeated requests create one order")
    void shouldCreateOneOrderForSimultaneousRequests() throws Exception {
        int requests = 10;
        String json = body(CUSTOMER, item(mouse, 1), item(cable, 1));
        var barrier = new CyclicBarrier(requests);
        List<Callable<String>> calls = new ArrayList<>();
        for (int i = 0; i < requests; i++) {
            calls.add(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                MvcTestResult result = post("key-1", json);
                return result.getResponse().getStatus() + " " + text(result, "$.id");
            });
        }

        List<String> responses = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(requests)) {
            for (var future : executor.invokeAll(calls, 30, TimeUnit.SECONDS)) {
                responses.add(future.get());
            }
        }

        assertThat(responses).hasSize(requests).allMatch(r -> r.startsWith("201 "));
        assertThat(responses.stream().distinct()).hasSize(1);
        assertThat(count("orders")).isEqualTo(1);
    }

    @Test
    @DisplayName("CA-16: without a key, every request creates an order")
    void shouldCreateOrderForEachRequestWithoutKey() {
        createOrder(CUSTOMER, item(mouse, 1));
        createOrder(CUSTOMER, item(mouse, 1));

        assertThat(count("orders")).isEqualTo(2);
    }

    @Test
    @DisplayName("CA-20: lists only the customer's orders, newest first")
    void shouldListNewestOrdersOfTheCustomer() {
        createOrder(CUSTOMER, item(mouse, 1));
        String second = createOrder(CUSTOMER, item(mouse, 2));
        String third = createOrder(CUSTOMER, item(mouse, 3));
        createOrder(UUID.randomUUID(), item(mouse, 4));

        MvcTestResult result = list(CUSTOMER, "&size=2");

        assertThat(this.<List<String>>read(result, "$.content[*].id")).containsExactly(third, second);
        assertThat(this.<Integer>read(result, "$.totalElements")).isEqualTo(3);
        assertThat(this.<Integer>read(result, "$.totalPages")).isEqualTo(2);
    }

    @Test
    @DisplayName("CA-21: customer without orders")
    void shouldReturnEmptyListForCustomerWithoutOrders() {
        MvcTestResult result = list(UUID.randomUUID(), "");

        assertThat(result).hasStatusOk();
        assertThat(this.<List<Object>>read(result, "$.content")).isEmpty();
        assertThat(this.<Integer>read(result, "$.totalElements")).isZero();
    }

    @Test
    void shouldReturnEmptyContentForPageBeyondTheLast() {
        createOrder(CUSTOMER, item(mouse, 1));

        MvcTestResult result = list(CUSTOMER, "&size=100&page=" + Integer.MAX_VALUE);

        assertThat(result).hasStatusOk();
        assertThat(this.<List<Object>>read(result, "$.content")).isEmpty();
    }

    @Test
    @DisplayName("CA-25: logs the order ID but not the customer ID")
    void shouldLogOrderWithoutCustomer(CapturedOutput output) {
        UUID customer = UUID.randomUUID();

        String id = createOrder(customer, item(mouse, 1));

        assertThat(output.getOut().lines().filter(line -> line.contains(id)))
                .singleElement().asString().contains("INFO");
        assertThat(output.getAll()).doesNotContain(customer.toString());
    }

    @Test
    @DisplayName("CA-27: the order of the items doesn't matter for a repeated request")
    void shouldAcceptRepeatedRequestWithItemsInAnotherOrder() {
        MvcTestResult first = post("key-1", body(CUSTOMER, item(mouse, 2), item(cable, 1)));

        MvcTestResult second = post("key-1", body(CUSTOMER, item(cable, 1), item(mouse, 2)));

        assertThat(second).hasStatus(201);
        assertThat(text(second, "$.id")).isEqualTo(text(first, "$.id"));
    }

    @Test
    @DisplayName("CA-29: the default page has the 20 newest orders")
    void shouldUseDefaultPageSize() {
        List<String> created = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            created.addFirst(createOrder(CUSTOMER, item(mouse, 1)));
        }

        assertThat(this.<List<String>>read(list(CUSTOMER, ""), "$.content[*].id"))
                .containsExactlyElementsOf(created.subList(0, 20));
    }

    @Test
    @DisplayName("CA-30: the three endpoints are documented with their errors")
    void shouldDocumentEndpoints() {
        MvcTestResult docs = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(docs).hasStatusOk();
        assertDocumented(docs, "$.paths['/api/v1/orders'].post", "201", "400", "409");
        assertDocumented(docs, "$.paths['/api/v1/orders'].get", "200", "400");
        assertDocumented(docs, "$.paths['/api/v1/orders/{orderId}'].get", "200", "400", "404");
    }

    @Test
    @DisplayName("CA-30: the documented error format is the one the API returns")
    void shouldDocumentTheRealErrorFormat() {
        MvcTestResult docs = mvc.get().uri("/v3/api-docs").exchange();
        List<String> schemas = read(docs, "$.paths..['application/problem+json'].schema['$ref']");
        MvcTestResult error = post(null, body(CUSTOMER));

        assertThat(schemas).hasSize(5).containsOnly("#/components/schemas/ApiProblem");
        assertThat(error).hasStatus(400);
        assertThat(this.<Map<String, Object>>read(docs, "$.components.schemas.ApiProblem.properties").keySet())
                .isEqualTo(this.<Map<String, Object>>read(error, "$").keySet());
        assertThat(this.<Map<String, Object>>read(docs, "$.components.schemas.InvalidField.properties").keySet())
                .isEqualTo(this.<Map<String, Object>>read(error, "$.errors[0]").keySet());
    }

    @Test
    @DisplayName("CA-31: sample products are available when enabled")
    void shouldLoadSampleProducts() {
        assertThat(jdbc.sql("SELECT count(*) FROM products WHERE name NOT LIKE 'Test %'")
                .query(Long.class).single()).isGreaterThanOrEqualTo(5);
    }

    @Test
    @DisplayName("CA-32: the list has only a summary of each order")
    void shouldListOnlySummaries() {
        createOrder(CUSTOMER, item(mouse, 1));

        assertThat(this.<Map<String, Object>>read(list(CUSTOMER, ""), "$.content[0]"))
                .containsOnlyKeys("id", "status", "total", "createdAt");
    }

    @Test
    @DisplayName("CA-33: a rejected request doesn't use up its key")
    void shouldAcceptCorrectedRequestWithTheSameKey() {
        assertThat(post("key-1", body(CUSTOMER, item(UUID.randomUUID(), 1)))).hasStatus(400);

        assertThat(post("key-1", body(CUSTOMER, item(mouse, 1)))).hasStatus(201);
    }

    @Test
    @DisplayName("CA-34: a fractional quantity creates nothing")
    void shouldRejectFractionalQuantity() {
        String json = body(CUSTOMER, "{\"productId\": \"%s\", \"quantity\": 1.5}".formatted(mouse));

        assertThat(post(null, json)).hasStatus(400);
        assertThat(count("orders")).isZero();
    }

    private void assertDocumented(MvcTestResult docs, String operation, String... responses) {
        assertThat(this.<String>read(docs, operation + ".summary")).isNotBlank();
        assertThat(this.<Map<String, Object>>read(docs, operation + ".responses"))
                .containsOnlyKeys(responses);
    }

    private String createOrder(UUID customer, String... items) {
        MvcTestResult result = post(null, body(customer, items));
        assertThat(result).hasStatus(201);
        return text(result, "$.id");
    }

    private MvcTestResult post(String key, String json) {
        var request = mvc.post().uri(ORDERS).contentType(MediaType.APPLICATION_JSON).content(json);
        if (key != null) {
            request.header("Idempotency-Key", key);
        }
        return request.exchange();
    }

    private MvcTestResult list(UUID customer, String parameters) {
        return mvc.get().uri(ORDERS + "?customerId=" + customer + parameters).exchange();
    }

    private String text(MvcTestResult result, String path) {
        return read(result, path);
    }

    private <V> V read(MvcTestResult result, String path) {
        try {
            return JsonPath.read(result.getResponse().getContentAsString(), path);
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private long count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Long.class).single();
    }

    private UUID insertProduct(String price) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO products (id, name, price) VALUES (?, ?, ?)")
                .params(id, "Test " + id, new BigDecimal(price)).update();
        return id;
    }

    private static String body(UUID customer, String... items) {
        return "{\"customerId\": \"%s\", \"items\": [%s]}".formatted(customer, String.join(",", items));
    }

    private static String item(UUID product, int quantity) {
        return "{\"productId\": \"%s\", \"quantity\": %d}".formatted(product, quantity);
    }
}
