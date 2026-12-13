-- Maison Parfums: PostgreSQL schema
-- Схема рассчитана на локальный запуск и подключение Java/Spring Boot backend.

CREATE EXTENSION IF NOT EXISTS citext;

CREATE TABLE IF NOT EXISTS users (
    id              BIGSERIAL PRIMARY KEY,
    email           CITEXT NOT NULL UNIQUE,
    password_hash   TEXT NOT NULL,
    display_name    VARCHAR(80) NOT NULL,
    role            VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER'
                    CHECK (role IN ('CUSTOMER', 'MANAGER', 'ADMIN')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS brands (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(120) NOT NULL UNIQUE,
    country         VARCHAR(80),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS perfumes (
    id              BIGSERIAL PRIMARY KEY,
    external_key    VARCHAR(160) NOT NULL UNIQUE,
    name            VARCHAR(180) NOT NULL,
    brand_id        BIGINT NOT NULL REFERENCES brands(id),
    release_year    SMALLINT CHECK (release_year BETWEEN 1800 AND 2100),
    gender          VARCHAR(20) NOT NULL CHECK (gender IN ('MALE', 'FEMALE', 'UNISEX')),
    family          VARCHAR(100),
    description     TEXT,
    image_url       TEXT,
    is_active       BOOLEAN NOT NULL DEFAULT true,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (brand_id, name)
);

CREATE TABLE IF NOT EXISTS notes (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS perfume_notes (
    perfume_id      BIGINT NOT NULL REFERENCES perfumes(id) ON DELETE CASCADE,
    note_id         BIGINT NOT NULL REFERENCES notes(id) ON DELETE RESTRICT,
    note_stage      VARCHAR(10) NOT NULL CHECK (note_stage IN ('TOP', 'HEART', 'BASE')),
    PRIMARY KEY (perfume_id, note_id, note_stage)
);

CREATE TABLE IF NOT EXISTS suppliers (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(160) NOT NULL UNIQUE,
    contact_email    CITEXT,
    phone           VARCHAR(30),
    is_active       BOOLEAN NOT NULL DEFAULT true
);

CREATE TABLE IF NOT EXISTS deliveries (
    id              BIGSERIAL PRIMARY KEY,
    supplier_id     BIGINT NOT NULL REFERENCES suppliers(id),
    delivery_number VARCHAR(50) NOT NULL UNIQUE,
    delivered_at    DATE NOT NULL DEFAULT CURRENT_DATE,
    status          VARCHAR(20) NOT NULL DEFAULT 'RECEIVED'
                    CHECK (status IN ('DRAFT', 'RECEIVED', 'CANCELLED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS delivery_items (
    id              BIGSERIAL PRIMARY KEY,
    delivery_id     BIGINT NOT NULL REFERENCES deliveries(id) ON DELETE CASCADE,
    perfume_id      BIGINT NOT NULL REFERENCES perfumes(id),
    quantity        INTEGER NOT NULL CHECK (quantity > 0),
    unit_cost       NUMERIC(10, 2) NOT NULL CHECK (unit_cost >= 0),
    shelf_life_days INTEGER NOT NULL CHECK (shelf_life_days > 0),
    UNIQUE (delivery_id, perfume_id)
);

CREATE TABLE IF NOT EXISTS stock_batches (
    id              BIGSERIAL PRIMARY KEY,
    delivery_item_id BIGINT NOT NULL REFERENCES delivery_items(id),
    perfume_id      BIGINT NOT NULL REFERENCES perfumes(id),
    received_at     DATE NOT NULL,
    expires_at      DATE NOT NULL,
    quantity_received INTEGER NOT NULL CHECK (quantity_received > 0),
    quantity_available INTEGER NOT NULL CHECK (quantity_available >= 0),
    CHECK (expires_at > received_at),
    CHECK (quantity_available <= quantity_received)
);

CREATE TABLE IF NOT EXISTS stores (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(120) NOT NULL UNIQUE,
    base_url        TEXT NOT NULL,
    is_active       BOOLEAN NOT NULL DEFAULT true
);

CREATE TABLE IF NOT EXISTS price_offers (
    id              BIGSERIAL PRIMARY KEY,
    perfume_id      BIGINT NOT NULL REFERENCES perfumes(id) ON DELETE CASCADE,
    store_id        BIGINT NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    volume_ml       INTEGER NOT NULL CHECK (volume_ml > 0),
    price           NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    currency        CHAR(3) NOT NULL DEFAULT 'RUB',
    product_url     TEXT NOT NULL,
    checked_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (perfume_id, store_id, volume_ml)
);

CREATE TABLE IF NOT EXISTS favorites (
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    perfume_id      BIGINT NOT NULL REFERENCES perfumes(id) ON DELETE CASCADE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, perfume_id)
);

CREATE TABLE IF NOT EXISTS orders (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id),
    status          VARCHAR(20) NOT NULL DEFAULT 'NEW'
                    CHECK (status IN ('NEW', 'CONFIRMED', 'CANCELLED', 'COMPLETED')),
    total_amount    NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS order_items (
    id              BIGSERIAL PRIMARY KEY,
    order_id        BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    perfume_id      BIGINT NOT NULL REFERENCES perfumes(id),
    quantity        INTEGER NOT NULL CHECK (quantity > 0),
    unit_price      NUMERIC(10, 2) NOT NULL CHECK (unit_price >= 0),
    UNIQUE (order_id, perfume_id)
);

CREATE TABLE IF NOT EXISTS reviews (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    perfume_id      BIGINT NOT NULL REFERENCES perfumes(id) ON DELETE CASCADE,
    rating          SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    review_text     VARCHAR(1000) NOT NULL CHECK (length(trim(review_text)) >= 5),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, perfume_id)
);

CREATE INDEX IF NOT EXISTS idx_perfumes_brand ON perfumes(brand_id);
CREATE INDEX IF NOT EXISTS idx_perfumes_gender ON perfumes(gender);
CREATE INDEX IF NOT EXISTS idx_stock_batches_fefo ON stock_batches(perfume_id, expires_at) WHERE quantity_available > 0;
CREATE INDEX IF NOT EXISTS idx_price_offers_perfume ON price_offers(perfume_id, price);
CREATE INDEX IF NOT EXISTS idx_orders_user ON orders(user_id, created_at DESC);

-- Представление для автоматического стоп-листа.
CREATE OR REPLACE VIEW perfume_stock AS
SELECT
    p.id AS perfume_id,
    p.name,
    COALESCE(SUM(sb.quantity_available), 0)::INTEGER AS available_quantity,
    (COALESCE(SUM(sb.quantity_available), 0) = 0) AS is_stop_listed,
    MIN(sb.expires_at) FILTER (WHERE sb.quantity_available > 0) AS nearest_expiration
FROM perfumes p
LEFT JOIN stock_batches sb ON sb.perfume_id = p.id
GROUP BY p.id, p.name;
