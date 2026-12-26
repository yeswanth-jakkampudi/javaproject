package com.panamamatrix.pricing;

import com.panamamatrix.exception.InvalidOptionException;

import java.util.Objects;

/**
 * Pure mathematical kernel for Black-Scholes-Merton European option pricing.
 *
 * <p>Has zero Spring, JPA, or off-heap dependencies. All normal-distribution
 * calculations delegate to {@link NormalDistribution}, and input rules live in
 * {@link PricingInputValidator}.
 *
 * <h2>Formulas (with optional continuous dividend yield {@code q})</h2>
 * <pre>
 *   d1 = [ ln(S / K) + (r - q + 0.5 * sigma^2) * T ] / (sigma * sqrt(T))
 *   d2 = d1 - sigma * sqrt(T)
 *
 *   Call Price (T &gt; 0): C = S * e^(-qT) * N(d1) - K * e^(-rT) * N(d2)
 *   Put  Price (T &gt; 0): P = K * e^(-rT) * N(-d2) - S * e^(-qT) * N(-d1)
 *
 *   At Expiry  (T = 0): C = max(S - K, 0),  P = max(K - S, 0)
 * </pre>
 *
 * <p><strong>ASSUMPTION (confirm with mentor):</strong> European Call and Put
 * pricing under Black-Scholes-Merton is the initial quantitative demonstrator.
 */
public final class BlackScholesMath {

    private BlackScholesMath() {
        // Utility class
    }

    /**
     * Prices an immutable {@link OptionContract} using Black-Scholes-Merton.
     *
     * @param contract non-null option contract
     * @return computed {@link PricingOutput}
     */
    public static PricingOutput price(OptionContract contract) {
        Objects.requireNonNull(contract, "contract must not be null");
        return price(
                contract.optionType(),
                contract.spotPrice(),
                contract.strikePrice(),
                contract.timeToMaturityYears(),
                contract.riskFreeRate(),
                contract.volatility(),
                contract.dividendYield()
        );
    }

    /**
     * Prices a European Call option with zero dividend yield ({@code q = 0}).
     */
    public static PricingOutput priceCall(
            double spot,
            double strike,
            double riskFreeRate,
            double volatility,
            double timeToExpiry
    ) {
        return price(OptionType.CALL, spot, strike, timeToExpiry, riskFreeRate, volatility, 0.0);
    }

    /**
     * Prices a European Put option with zero dividend yield ({@code q = 0}).
     */
    public static PricingOutput pricePut(
            double spot,
            double strike,
            double riskFreeRate,
            double volatility,
            double timeToExpiry
    ) {
        return price(OptionType.PUT, spot, strike, timeToExpiry, riskFreeRate, volatility, 0.0);
    }

    /**
     * Full primitive overload supporting both Call/Put and continuous dividend yield.
     *
     * <p>When {@code maturityYears == 0.0}, returns the exact intrinsic payoff at
     * expiry with {@code expired = true} and {@code d1 = d2 = Double.NaN} (avoids
     * division by zero in {@code sigma * sqrt(0)}).
     *
     * @throws InvalidOptionException if any input fails {@link PricingInputValidator}
     */
    public static PricingOutput price(
            OptionType optionType,
            double spot,
            double strike,
            double maturityYears,
            double riskFreeRate,
            double volatility,
            double dividendYield
    ) {
        PricingInputValidator.validate(
                optionType, spot, strike, maturityYears, riskFreeRate, volatility, dividendYield);

        if (maturityYears == 0.0) {
            double payoff = intrinsicValue(optionType, spot, strike);
            return new PricingOutput(payoff, Double.NaN, Double.NaN, true);
        }

        double sqrtT = Math.sqrt(maturityYears);
        double sigmaSqrtT = volatility * sqrtT;
        double d1 = calculateD1(spot, strike, riskFreeRate, volatility, maturityYears, dividendYield, sigmaSqrtT);
        double d2 = d1 - sigmaSqrtT;

        double discountedSpot = spot * Math.exp(-dividendYield * maturityYears);
        double discountedStrike = strike * Math.exp(-riskFreeRate * maturityYears);

        double rawPrice = switch (optionType) {
            case CALL -> discountedSpot * normalCdf(d1) - discountedStrike * normalCdf(d2);
            case PUT -> discountedStrike * normalCdf(-d2) - discountedSpot * normalCdf(-d1);
        };

        // Clamp negligible negative rounding noise (e.g., -1e-16 on deep OTM options).
        return new PricingOutput(Math.max(0.0, rawPrice), d1, d2, false);
    }

    /**
     * Computes immediate intrinsic payoff at expiration: {@code max(S-K, 0)} for Call,
     * {@code max(K-S, 0)} for Put.
     */
    public static double intrinsicValue(OptionType optionType, double spot, double strike) {
        return switch (optionType) {
            case CALL -> Math.max(spot - strike, 0.0);
            case PUT -> Math.max(strike - spot, 0.0);
        };
    }

    /**
     * Convenience delegate to {@link NormalDistribution#cumulativeDistribution(double)}.
     */
    public static double normalCdf(double z) {
        return NormalDistribution.cumulativeDistribution(z);
    }

    private static double calculateD1(
            double spot,
            double strike,
            double riskFreeRate,
            double volatility,
            double maturityYears,
            double dividendYield,
            double sigmaSqrtT
    ) {
        return (Math.log(spot / strike)
                + (riskFreeRate - dividendYield + 0.5 * volatility * volatility) * maturityYears)
                / sigmaSqrtT;
    }
}
