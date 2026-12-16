CREATE TABLE outbox_events (
    id UUID DEFAULT gen_random_uuid(),
    transaction_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,
    next_retry_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ,

    CONSTRAINT pk_outbox_events
        PRIMARY KEY (id),

    CONSTRAINT fk_outbox_events_transaction
        FOREIGN KEY (transaction_id)
        REFERENCES transactions (id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_outbox_events_transaction
        UNIQUE (transaction_id),

    CONSTRAINT chk_outbox_events_type
        CHECK (BTRIM(event_type) <> ''),

    CONSTRAINT chk_outbox_events_payload
        CHECK (jsonb_typeof(payload) = 'object'),

    CONSTRAINT chk_outbox_events_status
        CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED')),

    CONSTRAINT chk_outbox_events_retry_count
        CHECK (retry_count >= 0),

    CONSTRAINT chk_outbox_events_published_at
        CHECK (
            (status = 'PUBLISHED' AND published_at IS NOT NULL)
            OR
            (status <> 'PUBLISHED' AND published_at IS NULL)
        )
);

CREATE INDEX idx_outbox_events_pending
    ON outbox_events (next_retry_at, created_at)
    WHERE status = 'PENDING';