package com.panamamatrix.pricing;

/**
 * Immutable domain model representing a single European option contract.
 *
 * <p>Delegates all validation rules to {@link PricingInputValidator}. Allows
 * {@code timeToMaturityYears == 0.0} to represent an option at expiry.
 */
public record OptionContract(
        OptionType optionType,
        double spotPrice,
        double strikePrice,
        double timeToMaturityYears,
        double riskFreeRate,
        double volatility,
        double dividendYield
) {
    public OptionContract {
        PricingInputValidator.validate(
                optionType,
                spotPrice,
                strikePrice,
                timeToMaturityYears,
                riskFreeRate,
                volatility,
                dividendYield
        );
    }

    public static OptionContract withoutDividend(
            OptionType optionType,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility
    ) {
        return new OptionContract(
                optionType, spotPrice, strikePrice, timeToMaturityYears, riskFreeRate, volatility, 0.0);
    }
}
