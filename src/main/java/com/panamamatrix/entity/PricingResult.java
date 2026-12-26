package com.panamamatrix.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity storing the calculated Black-Scholes output for a {@link PricingRequest}.
 *
 * <p>Mapped to {@code pricing_results_v3} (Flyway V3) to coexist cleanly with
 * the V1 batch-run {@code pricing_results} table.
 */
@Entity
@Table(name = "pricing_results_v3")
public class PricingResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pricing_request_id", nullable = false, unique = true)
    private PricingRequest pricingRequest;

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

    protected PricingResult() {
        // Required by JPA
    }

    public PricingResult(
            PricingRequest pricingRequest,
            double computedPrice,
            Double d1,
            Double d2,
            boolean expired,
            long computeDurationNs
    ) {
        this.pricingRequest = pricingRequest;
        this.computedPrice = computedPrice;
        this.d1 = d1;
        this.d2 = d2;
        this.expired = expired;
        this.computeDurationNs = computeDurationNs;
    }

    @PrePersist
    void onCreate() {
        if (this.calculatedAt == null) {
            this.calculatedAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public PricingRequest getPricingRequest() {
        return pricingRequest;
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
