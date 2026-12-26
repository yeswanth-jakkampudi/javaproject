package com.panamamatrix.entity;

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
 * JPA entity mapped to the {@code instruments} table (Flyway V2).
 */
@Entity
@Table(name = "instruments")
public class InstrumentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "symbol", nullable = false, length = 32)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(name = "option_type", nullable = false, length = 10)
    private OptionType optionType;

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

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InstrumentEntity() {
        // Required by JPA
    }

    public InstrumentEntity(
            String symbol,
            OptionType optionType,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility,
            double dividendYield
    ) {
        Instant now = Instant.now();
        this.symbol = symbol;
        this.optionType = optionType;
        this.spotPrice = spotPrice;
        this.strikePrice = strikePrice;
        this.timeToMaturityYears = timeToMaturityYears;
        this.riskFreeRate = riskFreeRate;
        this.volatility = volatility;
        this.dividendYield = dividendYield;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(
            String symbol,
            OptionType optionType,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility,
            double dividendYield
    ) {
        this.symbol = symbol;
        this.optionType = optionType;
        this.spotPrice = spotPrice;
        this.strikePrice = strikePrice;
        this.timeToMaturityYears = timeToMaturityYears;
        this.riskFreeRate = riskFreeRate;
        this.volatility = volatility;
        this.dividendYield = dividendYield;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getSymbol() {
        return symbol;
    }

    public OptionType getOptionType() {
        return optionType;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
