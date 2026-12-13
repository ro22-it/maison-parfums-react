-- Схема базы данных Maison Parfums.
-- Этот файл соответствует миграции Flyway V1__init.sql и служит эталонным описанием структуры БД.

CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name  VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE perfumes (
    id           BIGSERIAL PRIMARY KEY,
    external_key VARCHAR(100) NOT NULL UNIQUE,
    name         VARCHAR(255) NOT NULL,
    brand        VARCHAR(120) NOT NULL,
    "year"       INTEGER,
    gender       VARCHAR(10)  NOT NULL,
    family       VARCHAR(120),
    image_url    VARCHAR(500),
    description  TEXT,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE notes (
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE perfume_notes (
    perfume_id BIGINT NOT NULL REFERENCES perfumes (id) ON DELETE CASCADE,
    note_id    BIGINT NOT NULL REFERENCES notes (id) ON DELETE CASCADE,
    PRIMARY KEY (perfume_id, note_id)
);

CREATE TABLE stores (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    website_url VARCHAR(500)
);

CREATE TABLE offers (
    id          BIGSERIAL PRIMARY KEY,
    perfume_id  BIGINT        NOT NULL REFERENCES perfumes (id) ON DELETE CASCADE,
    store_id    BIGINT        NOT NULL REFERENCES stores (id),
    volume_ml   INTEGER       NOT NULL,
    price       NUMERIC(12,2) NOT NULL,
    currency    VARCHAR(3)    NOT NULL DEFAULT 'RUB',
    product_url VARCHAR(500),
    checked_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE suppliers (
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(200) NOT NULL
);

CREATE TABLE deliveries (
    id              BIGSERIAL PRIMARY KEY,
    supplier_id     BIGINT       NOT NULL REFERENCES suppliers (id),
    delivery_number VARCHAR(100) NOT NULL UNIQUE,
    delivered_at    DATE         NOT NULL
);

CREATE TABLE delivery_items (
    id          BIGSERIAL PRIMARY KEY,
    delivery_id BIGINT        NOT NULL REFERENCES deliveries (id) ON DELETE CASCADE,
    perfume_id  BIGINT        NOT NULL REFERENCES perfumes (id),
    quantity    INTEGER       NOT NULL CHECK (quantity > 0),
    unit_cost   NUMERIC(12,2) NOT NULL
);

CREATE TABLE batches (
    id                 BIGSERIAL PRIMARY KEY,
    delivery_item_id   BIGINT  NOT NULL REFERENCES delivery_items (id) ON DELETE CASCADE,
    perfume_id         BIGINT  NOT NULL REFERENCES perfumes (id),
    quantity_received  INTEGER NOT NULL,
    quantity_available INTEGER NOT NULL,
    expires_at         DATE    NOT NULL
);

CREATE INDEX idx_batches_perfume_expiry ON batches (perfume_id, expires_at);

CREATE TABLE orders (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT        NOT NULL REFERENCES users (id),
    status       VARCHAR(20)   NOT NULL DEFAULT 'NEW',
    total_amount NUMERIC(12,2) NOT NULL DEFAULT 0,
    created_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE order_items (
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT        NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    perfume_id BIGINT        NOT NULL REFERENCES perfumes (id),
    quantity   INTEGER       NOT NULL,
    unit_price NUMERIC(12,2) NOT NULL
);

CREATE TABLE reviews (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id),
    perfume_id  BIGINT       NOT NULL REFERENCES perfumes (id) ON DELETE CASCADE,
    rating      INTEGER      NOT NULL CHECK (rating BETWEEN 1 AND 5),
    review_text VARCHAR(1000) NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, perfume_id)
);

CREATE TABLE favorites (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    perfume_id BIGINT NOT NULL REFERENCES perfumes (id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, perfume_id)
);
