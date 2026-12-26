package com.panamamatrix.entity;

import com.panamamatrix.pricing.OptionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * JPA entity mapped to the {@code option_inputs} table (Flyway V1).
 */
@Entity
@Table(name = "option_inputs")
public class OptionInputEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private PricingBatchEntity batch;

    @Column(name = "row_index", nullable = false)
    private int rowIndex;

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

    protected OptionInputEntity() {
        // Required by JPA
    }

    public OptionInputEntity(
            PricingBatchEntity batch,
            int rowIndex,
            OptionType optionType,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility,
            double dividendYield
    ) {
        this.batch = batch;
        this.rowIndex = rowIndex;
        this.optionType = optionType;
        this.spotPrice = spotPrice;
        this.strikePrice = strikePrice;
        this.timeToMaturityYears = timeToMaturityYears;
        this.riskFreeRate = riskFreeRate;
        this.volatility = volatility;
        this.dividendYield = dividendYield;
    }

    public UUID getId() {
        return id;
    }

    public PricingBatchEntity getBatch() {
        return batch;
    }

    public int getRowIndex() {
        return rowIndex;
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
}
