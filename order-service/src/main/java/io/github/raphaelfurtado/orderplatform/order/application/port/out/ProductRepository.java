package io.github.raphaelfurtado.orderplatform.order.application.port.out;

import io.github.raphaelfurtado.orderplatform.order.domain.Product;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ProductRepository {

    List<Product> findAllById(Collection<UUID> productIds);
}
