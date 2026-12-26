package com.panamamatrix.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * JPA entity mapped to the {@code pricing_results} table (Flyway V1).
 */
@Entity
@Table(name = "pricing_results")
public class PricingResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "option_input_id", nullable = false, unique = true)
    private OptionInputEntity optionInput;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private PricingBatchEntity batch;

    @Column(name = "computed_price", nullable = false)
    private double computedPrice;

    @Column(name = "d1")
    private Double d1;

    @Column(name = "d2")
    private Double d2;

    @Column(name = "delta")
    private Double delta;

    @Column(name = "gamma")
    private Double gamma;

    @Column(name = "vega")
    private Double vega;

    @Column(name = "theta")
    private Double theta;

    @Column(name = "rho")
    private Double rho;

    protected PricingResultEntity() {
        // Required by JPA
    }

    public PricingResultEntity(
            OptionInputEntity optionInput,
            PricingBatchEntity batch,
            double computedPrice,
            Double d1,
            Double d2
    ) {
        this.optionInput = optionInput;
        this.batch = batch;
        this.computedPrice = computedPrice;
        this.d1 = d1;
        this.d2 = d2;
    }

    public UUID getId() {
        return id;
    }

    public OptionInputEntity getOptionInput() {
        return optionInput;
    }

    public PricingBatchEntity getBatch() {
        return batch;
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

    public Double getDelta() {
        return delta;
    }

    public Double getGamma() {
        return gamma;
    }

    public Double getVega() {
        return vega;
    }

    public Double getTheta() {
        return theta;
    }

    public Double getRho() {
        return rho;
    }
}
