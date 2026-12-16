CREATE TABLE wallets (
    id UUID DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    balance NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_wallets
        PRIMARY KEY (id),

    CONSTRAINT fk_wallets_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_wallets_user_id
        UNIQUE (user_id),

    CONSTRAINT chk_wallets_balance
        CHECK (balance >= 0 AND balance <> 'NaN'::numeric),

    CONSTRAINT chk_wallets_status
        CHECK (status IN ('ACTIVE', 'BLOCKED', 'CLOSED'))
);