CREATE TABLE order_batch_allocations (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    batch_id BIGINT NOT NULL REFERENCES batches (id),
    perfume_id BIGINT NOT NULL REFERENCES perfumes (id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    restored_at TIMESTAMP
);

CREATE INDEX idx_order_batch_allocations_order ON order_batch_allocations (order_id);
