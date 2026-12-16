CREATE TABLE processed_events (
    event_id UUID NOT NULL,
    transaction_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_processed_events
        PRIMARY KEY (event_id),

    CONSTRAINT chk_processed_events_type
        CHECK (BTRIM(event_type) <> '')
);

CREATE INDEX idx_processed_events_transaction_id
    ON processed_events (transaction_id);