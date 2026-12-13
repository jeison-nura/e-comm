CREATE TABLE catalog.products (
    id          UUID           PRIMARY KEY,
    name        VARCHAR(150)   NOT NULL,
    description VARCHAR(2000)  NOT NULL,
    category    VARCHAR(80)    NOT NULL,
    price       NUMERIC(12, 2) NOT NULL CHECK (price > 0),
    active      BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ    NOT NULL,
    updated_at  TIMESTAMPTZ    NOT NULL,
    version     BIGINT         NOT NULL
);

CREATE INDEX idx_products_category ON catalog.products (lower(category));
CREATE INDEX idx_products_price ON catalog.products (price);
CREATE INDEX idx_products_name ON catalog.products (name);
