package com.panamamatrix.dto;

import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;

/**
 * REST response payload for {@code POST /api/v1/pricing/single}.
 *
 * <p>Uses boxed {@link Double} for {@code d1} and {@code d2} so expired
 * options ({@code T == 0}) serialize cleanly as JSON {@code null} instead of
 * non-standard {@code NaN}.
 */
public record SinglePriceResponse(
        OptionType optionType,
        EngineType engineType,
        double computedPrice,
        Double d1,
        Double d2,
        boolean expired,
        long computeDurationNs
) {
}
