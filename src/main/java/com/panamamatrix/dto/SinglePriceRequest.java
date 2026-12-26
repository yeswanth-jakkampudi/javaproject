package com.panamamatrix.dto;

import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionContract;
import com.panamamatrix.pricing.OptionType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * REST request payload for {@code POST /api/v1/pricing/single}.
 */
public record SinglePriceRequest(
        @NotNull(message = "optionType is required (CALL or PUT)")
        OptionType optionType,

        EngineType engineType,

        @NotNull(message = "spotPrice is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "spotPrice must be > 0")
        Double spotPrice,

        @NotNull(message = "strikePrice is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "strikePrice must be > 0")
        Double strikePrice,

        @NotNull(message = "timeToMaturityYears is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "timeToMaturityYears must be >= 0")
        Double timeToMaturityYears,

        @NotNull(message = "riskFreeRate is required")
        Double riskFreeRate,

        @NotNull(message = "volatility is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "volatility must be > 0")
        @DecimalMax(value = "10.0", inclusive = true, message = "volatility must be <= 10.0")
        Double volatility,

        Double dividendYield
) {
    public EngineType resolvedEngineType() {
        return engineType != null ? engineType : EngineType.HEAP;
    }

    public OptionContract toDomainContract() {
        double q = dividendYield != null ? dividendYield : 0.0;
        return new OptionContract(
                optionType,
                spotPrice,
                strikePrice,
                timeToMaturityYears,
                riskFreeRate,
                volatility,
                q
        );
    }
}
