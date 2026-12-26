package com.panamamatrix.dto;

import com.panamamatrix.entity.FinancialInstrument;
import com.panamamatrix.entity.PricingRequest;
import com.panamamatrix.entity.PricingRequestStatus;
import com.panamamatrix.entity.PricingResult;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;

import java.time.Instant;
import java.util.UUID;

/**
 * Response payload linking a {@link PricingRequest}, its parent
 * {@link FinancialInstrument}, and its associated {@link PricingResult}.
 */
public record PricingWorkflowResponse(
        UUID requestId,
        UUID resultId,
        UUID instrumentId,
        String symbol,
        EngineType engineType,
        OptionType optionType,
        PricingRequestStatus status,
        double spotPrice,
        double strikePrice,
        double timeToMaturityYears,
        double riskFreeRate,
        double volatility,
        double dividendYield,
        Double computedPrice,
        Double d1,
        Double d2,
        Boolean expired,
        Long computeDurationNs,
        Instant requestedAt,
        Instant calculatedAt
) {
    public static PricingWorkflowResponse from(PricingRequest request, PricingResult result) {
        FinancialInstrument instrument = request.getInstrument();
        return new PricingWorkflowResponse(
                request.getId(),
                result != null ? result.getId() : null,
                instrument.getId(),
                instrument.getSymbol(),
                request.getEngineType(),
                request.getOptionType(),
                request.getStatus(),
                request.getSpotPrice(),
                request.getStrikePrice(),
                request.getTimeToMaturityYears(),
                request.getRiskFreeRate(),
                request.getVolatility(),
                request.getDividendYield(),
                result != null ? result.getComputedPrice() : null,
                result != null ? result.getD1() : null,
                result != null ? result.getD2() : null,
                result != null ? result.isExpired() : null,
                result != null ? result.getComputeDurationNs() : null,
                request.getRequestedAt(),
                result != null ? result.getCalculatedAt() : null
        );
    }
}
