package io.github.raphaelfurtado.orderplatform.order.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.raphaelfurtado.orderplatform.order.application.port.in.CreateOrderCommand;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.CreateOrderCommand.Line;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.IdempotencyConflictException;
import io.github.raphaelfurtado.orderplatform.order.application.port.in.UnknownProductException;
import io.github.raphaelfurtado.orderplatform.order.application.port.out.IdempotencyKeys;
import io.github.raphaelfurtado.orderplatform.order.application.port.out.OrderEvents;
import io.github.raphaelfurtado.orderplatform.order.application.port.out.OrderRepository;
import io.github.raphaelfurtado.orderplatform.order.application.port.out.ProductRepository;
import io.github.raphaelfurtado.orderplatform.order.domain.Money;
import io.github.raphaelfurtado.orderplatform.order.domain.Order;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderCreated;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderItem;
import io.github.raphaelfurtado.orderplatform.order.domain.Product;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionOperations;

@ExtendWith(OutputCaptureExtension.class)
class CreateOrderServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-30T10:15:30Z");
    private static final UUID CUSTOMER = UUID.randomUUID();
    private static final Product MOUSE = product("Mouse", "10.50");
    private static final Product CABLE = product("Cable", "20.00");

    private final OrderRepository orders = mock();
    private final ProductRepository products = mock();
    private final IdempotencyKeys keys = mock();
    private final OrderEvents events = mock();
    private final CreateOrderService service =
            serviceWith(TransactionOperations.withoutTransaction());

    @Test
    void shouldCreateOrderWithNamesAndPricesFromTheProducts() {
        // Returned in another order on purpose: the database doesn't guarantee one.
        when(products.findAllById(any())).thenReturn(List.of(CABLE, MOUSE));

        Order order = service.create(command(null, new Line(MOUSE.id(), 2), new Line(CABLE.id(), 1)));

        assertThat(order.customerId()).isEqualTo(CUSTOMER);
        assertThat(order.createdAt()).isEqualTo(NOW);
        assertThat(order.items()).containsExactly(
                new OrderItem(MOUSE.id(), "Mouse", MOUSE.price(), 2),
                new OrderItem(CABLE.id(), "Cable", CABLE.price(), 1));
        verify(orders).add(order);

        var event = ArgumentCaptor.forClass(OrderCreated.class);
        verify(events).add(event.capture());
        assertThat(event.getValue()).isEqualTo(new OrderCreated(event.getValue().eventId(), NOW, order.id(),
                List.of(new OrderCreated.Item(MOUSE.id(), 2), new OrderCreated.Item(CABLE.id(), 1))));
    }

    @Test
    void shouldReportThePositionOfEveryUnknownProduct() {
        when(products.findAllById(any())).thenReturn(List.of(MOUSE));

        assertThatExceptionOfType(UnknownProductException.class)
                .isThrownBy(() -> service.create(command(null,
                        new Line(UUID.randomUUID(), 1), new Line(MOUSE.id(), 1), new Line(UUID.randomUUID(), 1))))
                .satisfies(e -> assertThat(e.linePositions()).containsExactly(0, 2));
        verify(orders, never()).add(any());
        verify(events, never()).add(any());
    }

    @Test
    void shouldReturnTheOriginalOrderEvenIfItsProductNoLongerExists() {
        Order original = existingOrder("key-1");

        Order repeated = service.create(command("key-1", new Line(CABLE.id(), 1), new Line(MOUSE.id(), 2)));

        assertThat(repeated).isSameAs(original);
        verify(orders, never()).add(any());
        verify(events, never()).add(any());
    }

    @Test
    void shouldRejectKeyUsedForAnotherQuantity() {
        existingOrder("key-1");

        assertThatExceptionOfType(IdempotencyConflictException.class).isThrownBy(
                () -> service.create(command("key-1", new Line(MOUSE.id(), 3), new Line(CABLE.id(), 1))));
    }

    @Test
    void shouldRejectKeyUsedByAnotherCustomer() {
        existingOrder("key-1");
        var command = new CreateOrderCommand(UUID.randomUUID(),
                List.of(new Line(MOUSE.id(), 2), new Line(CABLE.id(), 1)), Optional.of("key-1"));

        assertThatExceptionOfType(IdempotencyConflictException.class).isThrownBy(() -> service.create(command));
    }

    @Test
    void shouldLogOnlyNewOrders(CapturedOutput output) {
        when(products.findAllById(any())).thenReturn(List.of(MOUSE));
        Order created = service.create(command(null, new Line(MOUSE.id(), 1)));
        Order original = existingOrder("key-1");
        service.create(command("key-1", new Line(MOUSE.id(), 2), new Line(CABLE.id(), 1)));

        assertThat(output).contains("Order created, orderId=" + created.id()).doesNotContain(original.id().toString());
    }

    @Test
    void shouldNotLogAnOrderWhoseCommitFailed(CapturedOutput output) {
        when(products.findAllById(any())).thenReturn(List.of(MOUSE));
        CreateOrderService failing = serviceWith(new FailingCommit());

        assertThatExceptionOfType(TransactionSystemException.class)
                .isThrownBy(() -> failing.create(command(null, new Line(MOUSE.id(), 1))));
        verify(orders).add(any());
        assertThat(output).doesNotContain("Order created");
    }

    private CreateOrderService serviceWith(TransactionOperations transactions) {
        return new CreateOrderService(orders, products, keys, events, transactions, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    /** Runs the work and then fails, as when the database is lost during the commit. */
    private static class FailingCommit implements TransactionOperations {

        @Override
        public <T> T execute(TransactionCallback<T> action) throws TransactionException {
            action.doInTransaction(new SimpleTransactionStatus());
            throw new TransactionSystemException("commit failed");
        }
    }

    private Order existingOrder(String key) {
        Order order = Order.create(UUID.randomUUID(), CUSTOMER, List.of(
                new OrderItem(MOUSE.id(), "Mouse", MOUSE.price(), 2),
                new OrderItem(CABLE.id(), "Cable", CABLE.price(), 1)), NOW);
        when(keys.claim(eq(key), any())).thenReturn(Optional.of(order.id()));
        when(orders.findById(order.id())).thenReturn(Optional.of(order));
        return order;
    }

    private static CreateOrderCommand command(String key, Line... lines) {
        return new CreateOrderCommand(CUSTOMER, List.of(lines), Optional.ofNullable(key));
    }

    private static Product product(String name, String price) {
        return new Product(UUID.randomUUID(), name, new Money(new BigDecimal(price)));
    }
}
