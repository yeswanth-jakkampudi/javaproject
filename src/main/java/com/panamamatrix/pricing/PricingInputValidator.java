package com.panamamatrix.pricing;

import com.panamamatrix.exception.InvalidOptionException;

/**
 * Centralized validation rules for Black-Scholes-Merton option pricing inputs.
 *
 * <p>Keeping validation here separates business/domain rules from pure
 * numerical formulas in {@link BlackScholesMath} and {@link NormalDistribution},
 * and avoids duplicating checks across {@link Option}, {@link OptionContract},
 * and engine implementations.
 */
public final class PricingInputValidator {

    /** Sanity upper bound preventing absurd volatility inputs (1,000%). */
    public static final double MAX_VOLATILITY = 10.0;

    private PricingInputValidator() {
        // Utility class
    }

    /**
     * Validates all inputs required for Black-Scholes-Merton European option pricing.
     *
     * @param optionType   option direction ({@code CALL} or {@code PUT}), must be non-null
     * @param spotPrice    underlying spot price ({@code S}), must be finite and {@code > 0}
     * @param strikePrice  option strike price ({@code K}), must be finite and {@code > 0}
     * @param timeToExpiry time to expiry in years ({@code T}), must be finite and {@code >= 0}
     *                     ({@code 0.0} represents an expired contract at maturity)
     * @param riskFreeRate annualized risk-free rate ({@code r}), must be finite (negative allowed)
     * @param volatility   annualized volatility ({@code sigma}), must be finite and {@code 0 < sigma <= 10.0}
     * @param dividendYield continuous dividend yield ({@code q}), must be finite
     * @throws InvalidOptionException if any input violates quantitative constraints
     */
    public static void validate(
            OptionType optionType,
            double spotPrice,
            double strikePrice,
            double timeToExpiry,
            double riskFreeRate,
            double volatility,
            double dividendYield
    ) {
        if (optionType == null) {
            throw new InvalidOptionException("optionType must not be null (expected CALL or PUT)");
        }
        requirePositiveFinite("spotPrice", spotPrice);
        requirePositiveFinite("strikePrice", strikePrice);
        requireNonNegativeFinite("timeToMaturityYears", timeToExpiry);
        requireFinite("riskFreeRate", riskFreeRate);
        requirePositiveFinite("volatility", volatility);
        if (volatility > MAX_VOLATILITY) {
            throw new InvalidOptionException(
                    "volatility must be <= " + MAX_VOLATILITY + ", got: " + volatility);
        }
        requireFinite("dividendYield", dividendYield);
    }

    public static void requirePositiveFinite(String field, double value) {
        requireFinite(field, value);
        if (value <= 0.0) {
            throw new InvalidOptionException(field + " must be > 0, got: " + value);
        }
    }

    public static void requireNonNegativeFinite(String field, double value) {
        requireFinite(field, value);
        if (value < 0.0) {
            throw new InvalidOptionException(field + " must be >= 0, got: " + value);
        }
    }

    public static void requireFinite(String field, double value) {
        if (!Double.isFinite(value)) {
            throw new InvalidOptionException(field + " must be a finite number, got: " + value);
        }
    }
}
