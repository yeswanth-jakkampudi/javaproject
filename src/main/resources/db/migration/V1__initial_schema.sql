-- V1: Initial PanamaMatrix schema for pricing batches, option inputs, and pricing results.
-- Note: Never store raw off-heap memory addresses/pointers in PostgreSQL.
-- Quantitative pricing values use DOUBLE PRECISION to match IEEE-754 64-bit double in Java/FFM.

CREATE TABLE pricing_batches (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    batch_name                VARCHAR(120)     NOT NULL,
    engine_type               VARCHAR(20)      NOT NULL,
    status                    VARCHAR(20)      NOT NULL,
    total_contracts           INTEGER          NOT NULL,
    compute_duration_ns       BIGINT           NOT NULL DEFAULT 0,
    persist_duration_ms       BIGINT           NOT NULL DEFAULT 0,
    off_heap_bytes_allocated  BIGINT           NOT NULL DEFAULT 0,
    persisted_items           BOOLEAN          NOT NULL DEFAULT TRUE,
    created_at                TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    error_message             TEXT,

    CONSTRAINT chk_batches_engine_type
        CHECK (engine_type IN ('HEAP', 'OFF_HEAP', 'NATIVE_C')),
    CONSTRAINT chk_batches_status
        CHECK (status IN ('PENDING', 'RUNNING', 'COMPLETED', 'FAILED')),
    CONSTRAINT chk_batches_total_contracts
        CHECK (total_contracts >= 0),
    CONSTRAINT chk_batches_compute_duration
        CHECK (compute_duration_ns >= 0),
    CONSTRAINT chk_batches_off_heap_bytes
        CHECK (off_heap_bytes_allocated >= 0)
);

CREATE INDEX idx_pricing_batches_created_at
    ON pricing_batches (created_at DESC);

CREATE INDEX idx_pricing_batches_engine_type
    ON pricing_batches (engine_type);


CREATE TABLE option_inputs (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    batch_id                UUID             NOT NULL REFERENCES pricing_batches (id) ON DELETE CASCADE,
    row_index               INTEGER          NOT NULL,
    option_type             VARCHAR(10)      NOT NULL,
    spot_price              DOUBLE PRECISION NOT NULL,
    strike_price            DOUBLE PRECISION NOT NULL,
    time_to_maturity_years  DOUBLE PRECISION NOT NULL,
    risk_free_rate          DOUBLE PRECISION NOT NULL,
    volatility              DOUBLE PRECISION NOT NULL,
    dividend_yield          DOUBLE PRECISION NOT NULL DEFAULT 0.0,

    CONSTRAINT uq_option_inputs_batch_row
        UNIQUE (batch_id, row_index),
    CONSTRAINT chk_option_inputs_row_index
        CHECK (row_index >= 0),
    CONSTRAINT chk_option_inputs_type
        CHECK (option_type IN ('CALL', 'PUT')),
    CONSTRAINT chk_option_inputs_spot
        CHECK (spot_price > 0),
    CONSTRAINT chk_option_inputs_strike
        CHECK (strike_price > 0),
    CONSTRAINT chk_option_inputs_maturity
        CHECK (time_to_maturity_years > 0),
    CONSTRAINT chk_option_inputs_volatility
        CHECK (volatility > 0)
);

CREATE INDEX idx_option_inputs_batch_id
    ON option_inputs (batch_id);


CREATE TABLE pricing_results (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    option_input_id  UUID             NOT NULL UNIQUE REFERENCES option_inputs (id) ON DELETE CASCADE,
    batch_id         UUID             NOT NULL REFERENCES pricing_batches (id) ON DELETE CASCADE,
    computed_price   DOUBLE PRECISION NOT NULL,
    d1               DOUBLE PRECISION,
    d2               DOUBLE PRECISION,
    -- Greeks are nullable so Week 1 MVP stays minimal; populate if mentor confirms Greeks scope.
    delta            DOUBLE PRECISION,
    gamma            DOUBLE PRECISION,
    vega             DOUBLE PRECISION,
    theta            DOUBLE PRECISION,
    rho              DOUBLE PRECISION
);

CREATE INDEX idx_pricing_results_batch_id
    ON pricing_results (batch_id);
