CREATE TABLE transactions (
    id UUID DEFAULT gen_random_uuid(),
    wallet_id UUID NOT NULL,
    destination_wallet_id UUID,
    idempotency_key VARCHAR(100) NOT NULL,
    transaction_type VARCHAR(20) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    description VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_transactions
        PRIMARY KEY (id),

    CONSTRAINT fk_transactions_wallet
        FOREIGN KEY (wallet_id)
        REFERENCES wallets (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_transactions_destination_wallet
        FOREIGN KEY (destination_wallet_id)
        REFERENCES wallets (id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_transactions_idempotency
        UNIQUE (wallet_id, idempotency_key),

    CONSTRAINT chk_transactions_idempotency_key
        CHECK (BTRIM(idempotency_key) <> ''),

    CONSTRAINT chk_transactions_type
        CHECK (transaction_type IN ('TOP_UP', 'TRANSFER')),

    CONSTRAINT chk_transactions_amount
        CHECK (amount > 0 AND amount <> 'NaN'::numeric),

    CONSTRAINT chk_transactions_status
        CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED')),

    CONSTRAINT chk_transactions_destination
        CHECK (
            (transaction_type = 'TOP_UP'
                AND destination_wallet_id IS NULL)
            OR
            (transaction_type = 'TRANSFER'
                AND destination_wallet_id IS NOT NULL
                AND wallet_id <> destination_wallet_id)
        )
);

CREATE INDEX idx_transactions_wallet_created_at
    ON transactions (wallet_id, created_at DESC);

CREATE INDEX idx_transactions_destination_created_at
    ON transactions (destination_wallet_id, created_at DESC)
    WHERE destination_wallet_id IS NOT NULL;