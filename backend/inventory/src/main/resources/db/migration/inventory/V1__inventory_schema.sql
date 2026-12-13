-- product_id references catalog by identifier only: no cross-context foreign key.
CREATE TABLE inventory.inventory_items (
    id                 UUID        PRIMARY KEY,
    product_id         UUID        NOT NULL UNIQUE,
    available_quantity INTEGER     NOT NULL CHECK (available_quantity >= 0),
    version            BIGINT      NOT NULL,
    updated_at         TIMESTAMPTZ NOT NULL
);

CREATE TABLE inventory.stock_movements (
    id             UUID         PRIMARY KEY,
    product_id     UUID         NOT NULL,
    quantity_delta INTEGER      NOT NULL CHECK (quantity_delta <> 0),
    movement_type  VARCHAR(30)  NOT NULL
                   CHECK (movement_type IN ('RESTOCK', 'ORDER_DEDUCTION')),
    reference_id   UUID,
    created_by     UUID         NOT NULL,
    note           VARCHAR(255),
    created_at     TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_stock_movements_product
    ON inventory.stock_movements (product_id, created_at DESC);
