package io.github.raphaelfurtado.orderplatform.order.application.service;

import io.github.raphaelfurtado.orderplatform.order.application.port.in.CreateOrderCommand;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.CreateOrderCommand.Line;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.CreateOrderUseCase;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.IdempotencyConflictException;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.UnknownProductException;
import io.github.raphaelfurtado.orderplatform.order.application.port.out.IdempotencyKeys;
import io.github.raphaelfurtado.orderplatform.order.application.port.out.OrderEvents;
import io.github.raphaelfurtado.orderplatform.order.application.port.out.OrderRepository;
import io.github.raphaelfurtado.orderplatform.order.application.port.out.ProductRepository;
import io.github.raphaelfurtado.orderplatform.order.domain.Order;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderCreated;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderItem;
import io.github.raphaelfurtado.orderplatform.order.domain.Product;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

@Service
class CreateOrderService implements CreateOrderUseCase {

    private static final Logger log = LoggerFactory.getLogger(CreateOrderService.class);

    private final OrderRepository orders;
    private final ProductRepository products;
    private final IdempotencyKeys idempotencyKeys;
    private final OrderEvents events;
    private final TransactionOperations transactions;
    private final Clock clock;

    CreateOrderService(
            OrderRepository orders, ProductRepository products, IdempotencyKeys idempotencyKeys,
            OrderEvents events, TransactionOperations transactions, Clock clock) {
        this.orders = orders;
        this.products = products;
        this.idempotencyKeys = idempotencyKeys;
        this.events = events;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Override
    public Order create(CreateOrderCommand command) {
        UUID orderId = UUID.randomUUID();
        Order order = transactions.execute(status -> createOrFindOriginal(orderId, command));

        // Logged after the commit, so the log never mentions an order that wasn't saved.
        if (order.id().equals(orderId)) {
            log.info("Order created, orderId={}", orderId);
        }
        return order;
    }

    private Order createOrFindOriginal(UUID orderId, CreateOrderCommand command) {
        // Claimed before anything else, so a repeated request doesn't depend on the current products.
        // If the order is rejected below, the rollback releases the key.
        Optional<UUID> originalId = command.idempotencyKey().flatMap(key -> idempotencyKeys.claim(key, orderId));
        if (originalId.isPresent()) {
            return originalOrder(originalId.get(), command);
        }

        Order order = Order.create(orderId, command.customerId(), itemsOf(command.lines()), clock.instant());
        orders.add(order);
        events.add(OrderCreated.of(order, UUID.randomUUID()));
        return order;
    }

    private Order originalOrder(UUID originalId, CreateOrderCommand command) {
        Order original = orders.findById(originalId).orElseThrow();
        if (!isSameRequest(original, command)) {
            throw new IdempotencyConflictException();
        }
        return original;
    }

    private static boolean isSameRequest(Order order, CreateOrderCommand command) {
        Map<UUID, Integer> ordered = order.items().stream()
                .collect(Collectors.toMap(OrderItem::productId, OrderItem::quantity));
        Map<UUID, Integer> requested = command.lines().stream()
                .collect(Collectors.toMap(Line::productId, Line::quantity));
        return order.customerId().equals(command.customerId()) && ordered.equals(requested);
    }

    private List<OrderItem> itemsOf(List<Line> lines) {
        Map<UUID, Product> found = products.findAllById(lines.stream().map(Line::productId).toList()).stream()
                .collect(Collectors.toMap(Product::id, Function.identity()));

        List<Integer> unknown = IntStream.range(0, lines.size())
                .filter(i -> !found.containsKey(lines.get(i).productId()))
                .boxed()
                .toList();
        if (!unknown.isEmpty()) {
            throw new UnknownProductException(unknown);
        }

        return lines.stream()
                .map(line -> {
                    Product product = found.get(line.productId());
                    return new OrderItem(product.id(), product.name(), product.price(), line.quantity());
                })
                .toList();
    }
}
