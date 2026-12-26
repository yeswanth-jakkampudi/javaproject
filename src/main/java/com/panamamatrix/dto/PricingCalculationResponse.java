package com.panamamatrix.dto;

import com.panamamatrix.entity.PricingCalculationEntity;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;

import java.time.Instant;
import java.util.UUID;

/**
 * Response payload representing a persisted Black-Scholes pricing calculation result.
 *
 * <p>Uses boxed {@link Double} for {@code d1} and {@code d2} so expired options
 * ({@code T == 0}) serialize cleanly as JSON {@code null}.
 */
public record PricingCalculationResponse(
        UUID id,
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
        long computeDurationNs,
        Instant calculatedAt
) {
    public static PricingCalculationResponse from(PricingCalculationEntity entity) {
        return new PricingCalculationResponse(
                entity.getId(),
                entity.getInstrumentId(),
                entity.getSymbol(),
                entity.getOptionType(),
                entity.getEngineType(),
                entity.getSpotPrice(),
                entity.getStrikePrice(),
                entity.getTimeToMaturityYears(),
                entity.getRiskFreeRate(),
                entity.getVolatility(),
                entity.getDividendYield(),
                entity.getComputedPrice(),
                entity.getD1(),
                entity.getD2(),
                entity.isExpired(),
                entity.getComputeDurationNs(),
                entity.getCalculatedAt()
        );
    }
}
