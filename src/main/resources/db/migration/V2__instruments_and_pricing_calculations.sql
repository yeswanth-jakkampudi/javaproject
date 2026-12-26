-- V2: Add CRUD tables for financial instruments and standalone pricing calculation results.
-- Preserves V1 batch tables intact. Supports T = 0 (expired options) and IEEE-754 double precision.

CREATE TABLE instruments (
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

    CONSTRAINT chk_instruments_option_type
        CHECK (option_type IN ('CALL', 'PUT')),
    CONSTRAINT chk_instruments_spot_price
        CHECK (spot_price > 0),
    CONSTRAINT chk_instruments_strike_price
        CHECK (strike_price > 0),
    CONSTRAINT chk_instruments_maturity
        CHECK (time_to_maturity_years >= 0),
    CONSTRAINT chk_instruments_volatility
        CHECK (volatility > 0 AND volatility <= 10.0)
);

CREATE INDEX idx_instruments_symbol
    ON instruments (symbol);

CREATE INDEX idx_instruments_created_at
    ON instruments (created_at DESC);


CREATE TABLE pricing_calculations (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    instrument_id           UUID             REFERENCES instruments (id) ON DELETE SET NULL,
    symbol                  VARCHAR(32),
    option_type             VARCHAR(10)      NOT NULL,
    engine_type             VARCHAR(20)      NOT NULL,
    spot_price              DOUBLE PRECISION NOT NULL,
    strike_price            DOUBLE PRECISION NOT NULL,
    time_to_maturity_years  DOUBLE PRECISION NOT NULL,
    risk_free_rate          DOUBLE PRECISION NOT NULL,
    volatility              DOUBLE PRECISION NOT NULL,
    dividend_yield          DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    computed_price          DOUBLE PRECISION NOT NULL,
    d1                      DOUBLE PRECISION,
    d2                      DOUBLE PRECISION,
    expired                 BOOLEAN          NOT NULL DEFAULT FALSE,
    compute_duration_ns     BIGINT           NOT NULL DEFAULT 0,
    calculated_at           TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_pricing_calc_option_type
        CHECK (option_type IN ('CALL', 'PUT')),
    CONSTRAINT chk_pricing_calc_engine_type
        CHECK (engine_type IN ('HEAP', 'OFF_HEAP', 'NATIVE_C')),
    CONSTRAINT chk_pricing_calc_spot_price
        CHECK (spot_price > 0),
    CONSTRAINT chk_pricing_calc_strike_price
        CHECK (strike_price > 0),
    CONSTRAINT chk_pricing_calc_maturity
        CHECK (time_to_maturity_years >= 0),
    CONSTRAINT chk_pricing_calc_volatility
        CHECK (volatility > 0 AND volatility <= 10.0),
    CONSTRAINT chk_pricing_calc_computed_price
        CHECK (computed_price >= 0),
    CONSTRAINT chk_pricing_calc_duration
        CHECK (compute_duration_ns >= 0)
);

CREATE INDEX idx_pricing_calculations_calculated_at
    ON pricing_calculations (calculated_at DESC);

CREATE INDEX idx_pricing_calculations_instrument_id
    ON pricing_calculations (instrument_id);
