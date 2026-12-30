package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import io.github.raphaelfurtado.orderplatform.order.application.port.out.OrderEvents;
import io.github.raphaelfurtado.orderplatform.order.domain.OrderCreated;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
class OutboxOrderEvents implements OrderEvents {

    private final OutboxStore store;
    private final JsonMapper json;

    OutboxOrderEvents(OutboxStore store, JsonMapper json) {
        this.store = store;
        this.json = json;
    }

    @Override
    public void add(OrderCreated event) {
        String payload = json.writeValueAsString(OrderCreatedMessage.from(event));
        store.add(event.eventId(), OrderCreatedMessage.TYPE, event.orderId(), payload);
    }
}
