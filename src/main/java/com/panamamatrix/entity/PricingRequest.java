package com.panamamatrix.entity;

import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity storing an individual option pricing request linked to a
 * {@link FinancialInstrument}.
 *
 * <p>Relationships:
 * <ul>
 *   <li>Many {@code PricingRequest}s belong to one {@link FinancialInstrument}.</li>
 *   <li>One {@code PricingRequest} produces at most one {@link PricingResult}.</li>
 * </ul>
 */
@Entity
@Table(name = "pricing_requests")
public class PricingRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instrument_id", nullable = false)
    private FinancialInstrument instrument;

    @Enumerated(EnumType.STRING)
    @Column(name = "engine_type", nullable = false, length = 20)
    private EngineType engineType;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PricingRequestStatus status;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToOne(mappedBy = "pricingRequest", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private PricingResult pricingResult;

    protected PricingRequest() {
        // Required by JPA
    }

    public PricingRequest(
            FinancialInstrument instrument,
            EngineType engineType,
            OptionType optionType,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility,
            double dividendYield
    ) {
        this.instrument = instrument;
        this.engineType = engineType;
        this.optionType = optionType;
        this.spotPrice = spotPrice;
        this.strikePrice = strikePrice;
        this.timeToMaturityYears = timeToMaturityYears;
        this.riskFreeRate = riskFreeRate;
        this.volatility = volatility;
        this.dividendYield = dividendYield;
        this.status = PricingRequestStatus.PENDING;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.requestedAt == null) {
            this.requestedAt = now;
        }
        if (this.status == null) {
            this.status = PricingRequestStatus.PENDING;
        }
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    void setInstrument(FinancialInstrument instrument) {
        this.instrument = instrument;
    }

    public void markCompleted(PricingResult result) {
        this.status = PricingRequestStatus.COMPLETED;
        this.pricingResult = result;
        this.updatedAt = Instant.now();
    }

    public void markFailed() {
        this.status = PricingRequestStatus.FAILED;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public FinancialInstrument getInstrument() {
        return instrument;
    }

    public EngineType getEngineType() {
        return engineType;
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

    public PricingRequestStatus getStatus() {
        return status;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public PricingResult getPricingResult() {
        return pricingResult;
    }
}
