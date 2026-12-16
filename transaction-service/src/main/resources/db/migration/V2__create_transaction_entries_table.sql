CREATE TABLE transaction_entries (
    id UUID DEFAULT gen_random_uuid(),
    event_id UUID NOT NULL,
    wallet_id UUID NOT NULL,
    counterparty_wallet_id UUID,
    transaction_type VARCHAR(20) NOT NULL,
    entry_type VARCHAR(10) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    description VARCHAR(255),
    transaction_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_transaction_entries
        PRIMARY KEY (id),

    CONSTRAINT fk_transaction_entries_event
        FOREIGN KEY (event_id)
        REFERENCES processed_events (event_id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_transaction_entries_event_wallet
        UNIQUE (event_id, wallet_id),

    CONSTRAINT uk_transaction_entries_event_type
        UNIQUE (event_id, entry_type),

    CONSTRAINT chk_transaction_entries_type
        CHECK (transaction_type IN ('TOP_UP', 'TRANSFER')),

    CONSTRAINT chk_transaction_entries_entry_type
        CHECK (entry_type IN ('DEBIT', 'CREDIT')),

    CONSTRAINT chk_transaction_entries_amount
        CHECK (amount > 0 AND amount <> 'NaN'::numeric),

    CONSTRAINT chk_transaction_entries_counterparty
        CHECK (
            (
                transaction_type = 'TOP_UP'
                AND entry_type = 'CREDIT'
                AND counterparty_wallet_id IS NULL
            )
            OR
            (
                transaction_type = 'TRANSFER'
                AND counterparty_wallet_id IS NOT NULL
                AND wallet_id <> counterparty_wallet_id
            )
        )
);

CREATE INDEX idx_transaction_entries_wallet_date
    ON transaction_entries (wallet_id, transaction_at DESC, id DESC);

CREATE INDEX idx_transaction_entries_transaction_at
    ON transaction_entries (transaction_at);