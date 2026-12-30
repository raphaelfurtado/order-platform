CREATE TABLE products (
    id    uuid PRIMARY KEY,
    name  varchar(200)   NOT NULL,
    price numeric(10, 2) NOT NULL CHECK (price > 0)
);

CREATE TABLE orders (
    id          uuid PRIMARY KEY,
    customer_id uuid           NOT NULL,
    status      varchar(20)    NOT NULL,
    total       numeric(14, 2) NOT NULL,
    created_at  timestamptz    NOT NULL
);

CREATE INDEX idx_orders_customer ON orders (customer_id, created_at DESC, id DESC);

-- Name and price are copied from the product, so later changes don't affect existing orders.
CREATE TABLE order_items (
    order_id     uuid           NOT NULL REFERENCES orders (id),
    position     integer        NOT NULL,
    product_id   uuid           NOT NULL,
    product_name varchar(200)   NOT NULL,
    unit_price   numeric(10, 2) NOT NULL,
    quantity     integer        NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, position)
);

-- The key is stored before the order, so the foreign key is only checked at commit.
CREATE TABLE idempotency_keys (
    idempotency_key varchar(100) PRIMARY KEY,
    order_id        uuid NOT NULL REFERENCES orders (id) DEFERRABLE INITIALLY DEFERRED
);
