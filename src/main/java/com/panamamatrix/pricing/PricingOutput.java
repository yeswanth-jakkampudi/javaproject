package com.panamamatrix.pricing;

/**
 * Immutable result object returned by quantitative option pricing calculations.
 *
 * @param price   computed theoretical fair value (or intrinsic payoff when expired), always {@code >= 0}
 * @param d1      Black-Scholes {@code d1} parameter ({@code Double.NaN} when {@code T == 0})
 * @param d2      Black-Scholes {@code d2} parameter ({@code Double.NaN} when {@code T == 0})
 * @param expired {@code true} when evaluated at maturity ({@code T == 0.0}) using intrinsic payoff
 */
public record PricingOutput(
        double price,
        double d1,
        double d2,
        boolean expired
) {
    /**
     * Backward-compatible constructor for active (non-expired) pricing outputs.
     */
    public PricingOutput(double price, double d1, double d2) {
        this(price, d1, d2, false);
    }
}
