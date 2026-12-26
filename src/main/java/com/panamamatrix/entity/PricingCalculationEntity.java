package com.panamamatrix.entity;

import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity mapped to the {@code pricing_calculations} table (Flyway V2).
 *
 * <p>Persists standalone Black-Scholes pricing results triggered via
 * {@code POST /api/pricing/calculate}.
 */
@Entity
@Table(name = "pricing_calculations")
public class PricingCalculationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "instrument_id")
    private UUID instrumentId;

    @Column(name = "symbol", length = 32)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(name = "option_type", nullable = false, length = 10)
    private OptionType optionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "engine_type", nullable = false, length = 20)
    private EngineType engineType;

    @Column(name = "spot_price", nullable = false)
    private double spotPrice;

    @Column(name = "strike_price", nullable = false)
    private double strikePrice;

    @Column(name = "time_to_maturity_years", nullable = false)
    private double timeToMaturityYears;

    @Column(name = "risk_free_rate", nullable = false)
    private double riskFreeRate;

    @Column(name = "volatility", nullable = false)
    private double volatility;

    @Column(name = "dividend_yield", nullable = false)
    private double dividendYield;

    @Column(name = "computed_price", nullable = false)
    private double computedPrice;

    @Column(name = "d1")
    private Double d1;

    @Column(name = "d2")
    private Double d2;

    @Column(name = "expired", nullable = false)
    private boolean expired;

    @Column(name = "compute_duration_ns", nullable = false)
    private long computeDurationNs;

    @Column(name = "calculated_at", nullable = false, updatable = false)
    private Instant calculatedAt;

    protected PricingCalculationEntity() {
        // Required by JPA
    }

    public PricingCalculationEntity(
            UUID instrumentId,
            String symbol,
            OptionType optionType,
            EngineType engineType,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility,
            double dividendYield,
            double computedPrice,
            Double d1,
            Double d2,
            boolean expired,
            long computeDurationNs
    ) {
        this.instrumentId = instrumentId;
        this.symbol = symbol;
        this.optionType = optionType;
        this.engineType = engineType;
        this.spotPrice = spotPrice;
        this.strikePrice = strikePrice;
        this.timeToMaturityYears = timeToMaturityYears;
        this.riskFreeRate = riskFreeRate;
        this.volatility = volatility;
        this.dividendYield = dividendYield;
        this.computedPrice = computedPrice;
        this.d1 = d1;
        this.d2 = d2;
        this.expired = expired;
        this.computeDurationNs = computeDurationNs;
        this.calculatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getInstrumentId() {
        return instrumentId;
    }

    public String getSymbol() {
        return symbol;
    }

    public OptionType getOptionType() {
        return optionType;
    }

    public EngineType getEngineType() {
        return engineType;
    }

    public double getSpotPrice() {
        return spotPrice;
    }

    public double getStrikePrice() {
        return strikePrice;
    }

    public double getTimeToMaturityYears() {
        return timeToMaturityYears;
    }

    public double getRiskFreeRate() {
        return riskFreeRate;
    }

    public double getVolatility() {
        return volatility;
    }

    public double getDividendYield() {
        return dividendYield;
    }

    public double getComputedPrice() {
        return computedPrice;
    }

    public Double getD1() {
        return d1;
    }

    public Double getD2() {
        return d2;
    }

    public boolean isExpired() {
        return expired;
    }

    public long getComputeDurationNs() {
        return computeDurationNs;
    }

    public Instant getCalculatedAt() {
        return calculatedAt;
    }
}
