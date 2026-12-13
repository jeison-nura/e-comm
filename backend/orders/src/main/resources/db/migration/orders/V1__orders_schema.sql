-- user_id and product_id reference other contexts by identifier only.
CREATE TABLE orders.orders (
    id         UUID           PRIMARY KEY,
    user_id    UUID           NOT NULL,
    total      NUMERIC(14, 2) NOT NULL CHECK (total > 0),
    status     VARCHAR(20)    NOT NULL CHECK (status = 'CREATED'),
    created_at TIMESTAMPTZ    NOT NULL,
    updated_at TIMESTAMPTZ    NOT NULL,
    version    BIGINT         NOT NULL
);

CREATE INDEX idx_orders_user ON orders.orders (user_id, created_at DESC);

CREATE TABLE orders.order_items (
    id           UUID           PRIMARY KEY,
    order_id     UUID           NOT NULL REFERENCES orders.orders (id),
    product_id   UUID           NOT NULL,
    product_name VARCHAR(150)   NOT NULL,
    quantity     INTEGER        NOT NULL CHECK (quantity > 0),
    unit_price   NUMERIC(12, 2) NOT NULL CHECK (unit_price > 0),
    UNIQUE (order_id, product_id)
);

-- The key is claimed before the order row exists, hence the deferred foreign key.
CREATE TABLE orders.idempotency_records (
    id              UUID        PRIMARY KEY,
    user_id         UUID        NOT NULL,
    idempotency_key UUID        NOT NULL,
    request_hash    VARCHAR(64) NOT NULL,
    order_id        UUID        NOT NULL
                    REFERENCES orders.orders (id) DEFERRABLE INITIALLY DEFERRED,
    created_at      TIMESTAMPTZ NOT NULL,
    UNIQUE (user_id, idempotency_key)
);
