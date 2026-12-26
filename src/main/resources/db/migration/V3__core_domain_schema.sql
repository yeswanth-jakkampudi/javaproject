-- V3: Core normalized domain schema for FinancialInstrument, PricingRequest, and PricingResult.
-- Relationships:
--   financial_instruments (1) ---> (N) pricing_requests
--   pricing_requests      (1) ---> (1) pricing_results

CREATE TABLE financial_instruments (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    symbol                  VARCHAR(32)      NOT NULL,
    option_type             VARCHAR(10)      NOT NULL,
    spot_price              DOUBLE PRECISION NOT NULL,
    strike_price            DOUBLE PRECISION NOT NULL,
    time_to_maturity_years  DOUBLE PRECISION NOT NULL,
    risk_free_rate          DOUBLE PRECISION NOT NULL,
    volatility              DOUBLE PRECISION NOT NULL,
    dividend_yield          DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    created_at              TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_fi_option_type
        CHECK (option_type IN ('CALL', 'PUT')),
    CONSTRAINT chk_fi_spot_price
        CHECK (spot_price > 0),
    CONSTRAINT chk_fi_strike_price
        CHECK (strike_price > 0),
    CONSTRAINT chk_fi_maturity
        CHECK (time_to_maturity_years >= 0),
    CONSTRAINT chk_fi_volatility
        CHECK (volatility > 0 AND volatility <= 10.0)
);

CREATE INDEX idx_financial_instruments_symbol
    ON financial_instruments (symbol);


CREATE TABLE pricing_requests (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    instrument_id           UUID             NOT NULL REFERENCES financial_instruments (id) ON DELETE CASCADE,
    engine_type             VARCHAR(20)      NOT NULL DEFAULT 'HEAP',
    option_type             VARCHAR(10)      NOT NULL,
    spot_price              DOUBLE PRECISION NOT NULL,
    strike_price            DOUBLE PRECISION NOT NULL,
    time_to_maturity_years  DOUBLE PRECISION NOT NULL,
    risk_free_rate          DOUBLE PRECISION NOT NULL,
    volatility              DOUBLE PRECISION NOT NULL,
    dividend_yield          DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    status                  VARCHAR(20)      NOT NULL DEFAULT 'PENDING',
    requested_at            TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_pr_req_engine_type
        CHECK (engine_type IN ('HEAP', 'OFF_HEAP', 'NATIVE_C')),
    CONSTRAINT chk_pr_req_option_type
        CHECK (option_type IN ('CALL', 'PUT')),
    CONSTRAINT chk_pr_req_spot_price
        CHECK (spot_price > 0),
    CONSTRAINT chk_pr_req_strike_price
        CHECK (strike_price > 0),
    CONSTRAINT chk_pr_req_maturity
        CHECK (time_to_maturity_years >= 0),
    CONSTRAINT chk_pr_req_volatility
        CHECK (volatility > 0 AND volatility <= 10.0),
    CONSTRAINT chk_pr_req_status
        CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED'))
);

CREATE INDEX idx_pricing_requests_instrument_id
    ON pricing_requests (instrument_id);

CREATE INDEX idx_pricing_requests_requested_at
    ON pricing_requests (requested_at DESC);


CREATE TABLE pricing_results_v3 (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pricing_request_id      UUID             NOT NULL UNIQUE REFERENCES pricing_requests (id) ON DELETE CASCADE,
    computed_price          DOUBLE PRECISION NOT NULL,
    d1                      DOUBLE PRECISION,
    d2                      DOUBLE PRECISION,
    expired                 BOOLEAN          NOT NULL DEFAULT FALSE,
    compute_duration_ns     BIGINT           NOT NULL DEFAULT 0,
    calculated_at           TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_pr_res_v3_computed_price
        CHECK (computed_price >= 0),
    CONSTRAINT chk_pr_res_v3_duration
        CHECK (compute_duration_ns >= 0)
);

CREATE INDEX idx_pricing_results_v3_calculated_at
    ON pricing_results_v3 (calculated_at DESC);
