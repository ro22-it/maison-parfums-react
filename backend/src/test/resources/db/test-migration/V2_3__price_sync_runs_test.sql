CREATE TABLE price_sync_runs (
    id BIGSERIAL PRIMARY KEY,
    trigger_type VARCHAR(16) NOT NULL,
    started_at TIMESTAMP NOT NULL,
    finished_at TIMESTAMP NOT NULL,
    configured_stores INTEGER NOT NULL,
    updated_offers INTEGER NOT NULL,
    failed_stores INTEGER NOT NULL
);

CREATE INDEX idx_price_sync_runs_started ON price_sync_runs (started_at DESC);
