-- Idempotency-Key store: unique constraint enforces exactly-once processing.
-- The IdempotencyFilter inserts here before forwarding POST requests;
-- a duplicate-key violation signals an already-processed request (→ 409).
CREATE TABLE IF NOT EXISTS idempotency_keys (
    id              BIGSERIAL    PRIMARY KEY,
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_idempotency_keys_key ON idempotency_keys (idempotency_key);

-- Prune keys older than 24 h via pg_cron or an external scheduler.
-- Example (requires pg_cron extension):
--   SELECT cron.schedule('purge-idempotency-keys', '0 * * * *',
--       $$DELETE FROM idempotency_keys WHERE created_at < NOW() - INTERVAL '24 hours'$$);
