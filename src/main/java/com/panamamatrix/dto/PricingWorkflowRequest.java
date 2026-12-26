package com.panamamatrix.dto;

import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Request payload for the transactional pricing workflow
 * ({@code POST /api/pricing/workflow}).
 *
 * <p>Supply either an existing {@code instrumentId} or direct option parameters.
 * When {@code instrumentId} is omitted, a new {@code FinancialInstrument} record
 * is created so every {@code PricingRequest} stays associated with an instrument.
 */
public record PricingWorkflowRequest(
        UUID instrumentId,

        @Size(max = 32, message = "symbol must be at most 32 characters")
        String symbol,

        EngineType engineType,

        OptionType optionType,

        @DecimalMin(value = "0.0", inclusive = false, message = "spotPrice must be > 0")
        Double spotPrice,

        @DecimalMin(value = "0.0", inclusive = false, message = "strikePrice must be > 0")
        Double strikePrice,

        @DecimalMin(value = "0.0", inclusive = true, message = "timeToMaturityYears must be >= 0")
        Double timeToMaturityYears,

        Double riskFreeRate,

        @DecimalMin(value = "0.0", inclusive = false, message = "volatility must be > 0")
        @DecimalMax(value = "10.0", inclusive = true, message = "volatility must be <= 10.0")
        Double volatility,

        Double dividendYield
) {
    public EngineType resolvedEngineType() {
        return engineType != null ? engineType : EngineType.HEAP;
    }

    public double resolvedDividendYield() {
        return dividendYield != null ? dividendYield : 0.0;
    }
}
