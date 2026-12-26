package com.panamamatrix.dto;

import com.panamamatrix.entity.InstrumentEntity;
import com.panamamatrix.pricing.OptionType;

import java.time.Instant;
import java.util.UUID;

/**
 * Response payload representing a persisted European option instrument.
 */
public record InstrumentResponse(
        UUID id,
        String symbol,
        OptionType optionType,
        double spotPrice,
        double strikePrice,
        double timeToMaturityYears,
        double riskFreeRate,
        double volatility,
        double dividendYield,
        Instant createdAt,
        Instant updatedAt
) {
    public static InstrumentResponse from(InstrumentEntity entity) {
        return new InstrumentResponse(
                entity.getId(),
                entity.getSymbol(),
                entity.getOptionType(),
                entity.getSpotPrice(),
                entity.getStrikePrice(),
                entity.getTimeToMaturityYears(),
                entity.getRiskFreeRate(),
                entity.getVolatility(),
                entity.getDividendYield(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
