CREATE TABLE transaction_summaries (
    id UUID DEFAULT gen_random_uuid(),
    transaction_type VARCHAR(20) NOT NULL,
    window_start TIMESTAMPTZ NOT NULL,
    window_end TIMESTAMPTZ NOT NULL,
    total_transactions BIGINT NOT NULL DEFAULT 0,
    total_amount NUMERIC(25, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_transaction_summaries
        PRIMARY KEY (id),

    CONSTRAINT uk_transaction_summaries_window
        UNIQUE (window_start, transaction_type),

    CONSTRAINT chk_transaction_summaries_type
        CHECK (transaction_type IN ('TOP_UP', 'TRANSFER')),

    CONSTRAINT chk_transaction_summaries_window
        CHECK (
            window_end = window_start + INTERVAL '1 minute'
        ),

    CONSTRAINT chk_transaction_summaries_alignment
        CHECK (
            EXTRACT(SECOND FROM window_start) = 0
        ),

    CONSTRAINT chk_transaction_summaries_count
        CHECK (total_transactions >= 0),

    CONSTRAINT chk_transaction_summaries_amount
        CHECK (
            total_amount >= 0
            AND total_amount <> 'NaN'::numeric
        )
);