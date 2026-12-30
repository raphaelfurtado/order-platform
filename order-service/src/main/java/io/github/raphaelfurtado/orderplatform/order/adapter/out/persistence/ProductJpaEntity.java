package io.github.raphaelfurtado.orderplatform.order.adapter.out.persistence;

import io.github.raphaelfurtado.orderplatform.order.domain.Money;
import io.github.raphaelfurtado.orderplatform.order.domain.Product;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "products")
class ProductJpaEntity {

    @Id
    private UUID id;

    private String name;

    private BigDecimal price;

    protected ProductJpaEntity() {
    }

    Product toDomain() {
        return new Product(id, name, new Money(price));
    }
}
