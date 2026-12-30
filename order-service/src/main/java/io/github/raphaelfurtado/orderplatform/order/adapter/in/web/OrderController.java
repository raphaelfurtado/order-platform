package io.github.raphaelfurtado.orderplatform.order.adapter.in.web;

import io.github.raphaelfurtado.orderplatform.order.application.port.in.CreateOrderUseCase;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.GetOrderUseCase;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.ListOrdersUseCase;
import io.github.raphaelfurtado.orderplatform.order.domain.Order;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = OrderController.PATH, produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Orders")
class OrderController {

    static final String PATH = "/api/v1/orders";
    static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    private static final String PROBLEM = MediaType.APPLICATION_PROBLEM_JSON_VALUE;

    private final CreateOrderUseCase createOrder;
    private final GetOrderUseCase getOrder;
    private final ListOrdersUseCase listOrders;

    OrderController(CreateOrderUseCase createOrder, GetOrderUseCase getOrder, ListOrdersUseCase listOrders) {
        this.createOrder = createOrder;
        this.getOrder = getOrder;
        this.listOrders = listOrders;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Create an order", description = "Prices come from the store, never from the request.")
    @ApiResponse(responseCode = "201", description = "Order created, or original order of a repeated request")
    @ApiResponse(responseCode = "400", description = "Invalid request or unknown product",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "409", description = "Idempotency key already used for a different request",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ApiProblem.class)))
    ResponseEntity<OrderResponse> create(
            @RequestHeader(name = IDEMPOTENCY_KEY, required = false)
            @Size(max = 100) @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
            @Parameter(description = "Repeating a request with the same key returns the original order")
            String idempotencyKey,
            @RequestBody @Valid CreateOrderRequest request) {
        Order order = createOrder.create(request.toCommand(idempotencyKey));
        return ResponseEntity.created(URI.create(PATH + "/" + order.id())).body(OrderResponse.from(order));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get an order")
    @ApiResponse(responseCode = "200", description = "Order found")
    @ApiResponse(responseCode = "400", description = "Invalid order ID",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ApiProblem.class)))
    @ApiResponse(responseCode = "404", description = "Order not found",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ApiProblem.class)))
    OrderResponse get(@PathVariable UUID orderId) {
        return getOrder.findById(orderId).map(OrderResponse::from).orElseThrow(OrderNotFoundException::new);
    }

    @GetMapping
    @Operation(summary = "List the orders of a customer, newest first")
    @ApiResponse(responseCode = "200", description = "Page of orders, empty when there are none")
    @ApiResponse(responseCode = "400", description = "Invalid customer ID or pagination",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ApiProblem.class)))
    OrderPageResponse list(
            @RequestParam @Parameter(example = "7c9e6679-7425-40de-944b-e07fc1f90ae7") UUID customerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return OrderPageResponse.from(listOrders.listByCustomer(customerId, page, size));
    }
}
