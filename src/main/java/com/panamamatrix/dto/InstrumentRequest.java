package com.panamamatrix.dto;

import com.panamamatrix.pricing.OptionType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating or updating an option instrument via
 * {@code POST /api/instruments} and {@code PUT /api/instruments/{id}}.
 */
public record InstrumentRequest(
        @NotBlank(message = "symbol is required")
        @Size(max = 32, message = "symbol must be at most 32 characters")
        String symbol,

        @NotNull(message = "optionType is required (CALL or PUT)")
        OptionType optionType,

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
    public String normalizedSymbol() {
        return symbol.trim().toUpperCase();
    }

    public double resolvedDividendYield() {
        return dividendYield != null ? dividendYield : 0.0;
    }
}
