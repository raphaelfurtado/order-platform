package io.github.raphaelfurtado.orderplatform.order.adapter.out.persistence;

import io.github.raphaelfurtado.orderplatform.order.application.port.out.ProductRepository;
import io.github.raphaelfurtado.orderplatform.order.domain.Product;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class ProductPersistenceAdapter implements ProductRepository {

    private final ProductJpaRepository products;

    ProductPersistenceAdapter(ProductJpaRepository products) {
        this.products = products;
    }

    @Override
    public List<Product> findAllById(Collection<UUID> productIds) {
        return products.findAllById(productIds).stream().map(ProductJpaEntity::toDomain).toList();
    }
}
