CREATE TABLE categories
(
    id              UUID PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    required_schema JSONB        NOT NULL
);

CREATE TABLE products
(
    id          UUID PRIMARY KEY,
    name        VARCHAR(225)             NOT NULL,
    category_id UUID                     NOT NULL REFERENCES categories (id),
    price       NUMERIC(12, 2)           NOT NULL,
    sku         VARCHAR(100) UNIQUE      NOT NULL,
    quantity    INTEGER                  NOT NULL,
    merchant    UUID                     NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE product_attributes
(
    id         UUID PRIMARY KEY,
    product_id UUID  NOT NULL REFERENCES products (id),
    attributes JSONB NOT NULL
);

CREATE TABLE product_variants
(
    id         UUID PRIMARY KEY,
    product_id UUID           NOT NULL REFERENCES products (id),
    attributes JSONB          NOT NULL,
    price      NUMERIC(12, 2) NOT NULL,
    quantity   INTEGER        NOT NULL
);

CREATE TABLE product_relationships
(
    source       UUID NOT NULL REFERENCES products (id),
    target       UUID NOT NULL REFERENCES products (id),
    relationship VARCHAR(100),
    weight       NUMERIC(5, 2) DEFAULT 1.0,
    PRIMARY KEY (source, target, relationship)
);