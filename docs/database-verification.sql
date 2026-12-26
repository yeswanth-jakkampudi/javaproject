-- ============================================================================
-- PanamaMatrix PostgreSQL Verification Queries
-- Run in psql, pgAdmin, or DBeaver after starting the app (Flyway V1-V3).
-- ============================================================================

-- 1. Verify applied Flyway migrations
SELECT installed_rank, version, description, type, installed_on, success
FROM flyway_schema_history
ORDER BY installed_rank;

-- 2. Inspect tables created in the public schema
SELECT table_name
FROM information_schema.tables
WHERE table_schema = 'public'
ORDER BY table_name;

-- 3. Verify foreign key constraints across core domain tables
SELECT
    tc.table_name,
    kcu.column_name,
    ccu.table_name AS referenced_table,
    ccu.column_name AS referenced_column,
    rc.delete_rule
FROM information_schema.table_constraints tc
JOIN information_schema.key_column_usage kcu
    ON tc.constraint_name = kcu.constraint_name
JOIN information_schema.constraint_column_usage ccu
    ON ccu.constraint_name = tc.constraint_name
JOIN information_schema.referential_constraints rc
    ON tc.constraint_name = rc.constraint_name
WHERE tc.constraint_type = 'FOREIGN KEY'
  AND tc.table_schema = 'public'
ORDER BY tc.table_name, kcu.column_name;

-- 4. List all stored financial instruments
SELECT
    id,
    symbol,
    option_type,
    spot_price,
    strike_price,
    time_to_maturity_years,
    risk_free_rate,
    volatility,
    dividend_yield,
    created_at,
    updated_at
FROM financial_instruments
ORDER BY created_at DESC;

-- 5. List pricing requests joined with their parent instrument and result
SELECT
    fi.symbol,
    pr.id                 AS request_id,
    pr.engine_type,
    pr.option_type,
    pr.spot_price,
    pr.strike_price,
    pr.time_to_maturity_years,
    pr.volatility,
    pr.status,
    res.id                AS result_id,
    res.computed_price,
    res.d1,
    res.d2,
    res.expired,
    res.compute_duration_ns,
    pr.requested_at,
    res.calculated_at
FROM pricing_requests pr
JOIN financial_instruments fi
    ON fi.id = pr.instrument_id
LEFT JOIN pricing_results_v3 res
    ON res.pricing_request_id = pr.id
ORDER BY pr.requested_at DESC;

-- 6. Row counts across all PanamaMatrix tables
SELECT 'financial_instruments'  AS table_name, COUNT(*) AS row_count FROM financial_instruments
UNION ALL
SELECT 'pricing_requests',                     COUNT(*) FROM pricing_requests
UNION ALL
SELECT 'pricing_results_v3',                   COUNT(*) FROM pricing_results_v3
UNION ALL
SELECT 'instruments',                          COUNT(*) FROM instruments
UNION ALL
SELECT 'pricing_calculations',                 COUNT(*) FROM pricing_calculations
UNION ALL
SELECT 'pricing_batches',                      COUNT(*) FROM pricing_batches
UNION ALL
SELECT 'option_inputs',                        COUNT(*) FROM option_inputs
UNION ALL
SELECT 'pricing_results',                      COUNT(*) FROM pricing_results;

-- 7. Verify standalone REST API tables (V2)
SELECT
    id,
    instrument_id,
    symbol,
    option_type,
    engine_type,
    computed_price,
    d1,
    d2,
    expired,
    calculated_at
FROM pricing_calculations
ORDER BY calculated_at DESC
LIMIT 20;
