package com.panamamatrix.dto;

import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Request payload for {@code POST /api/pricing/calculate}.
 *
 * <p>Callers may supply either:
 * <ul>
 *   <li>an existing {@code instrumentId} (parameters are loaded from the database), or</li>
 *   <li>direct option parameters ({@code optionType}, {@code spotPrice}, {@code strikePrice},
 *       {@code timeToMaturityYears}, {@code riskFreeRate}, {@code volatility}).</li>
 * </ul>
 */
public record PricingCalculateRequest(
        UUID instrumentId,

        @Size(max = 32, message = "symbol must be at most 32 characters")
        String symbol,

        OptionType optionType,

        EngineType engineType,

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
