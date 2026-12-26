package com.panamamatrix.pricing;

/**
 * Strategy interface for quantitative option pricing models.
 *
 * <p><strong>OOP &amp; SOLID Concepts Demonstrated:</strong>
 * <ul>
 *   <li><strong>Interface &amp; Abstraction:</strong> Separates pricing math from
 *       option data structures so new models (e.g., Binomial Tree, Monte Carlo)
 *       can be added without modifying {@link Option} (Open/Closed Principle).</li>
 *   <li><strong>Polymorphism:</strong> {@link #price(Option)} accepts any
 *       {@link Option} subtype ({@link CallOption}, {@link PutOption}, etc.)
 *       without caller branching.</li>
 *   <li><strong>Dependency Inversion:</strong> High-level services depend on
 *       {@code PricingModel} rather than concrete formula classes.</li>
 * </ul>
 */
public interface PricingModel {

    /**
     * Returns the unique, human-readable name of this pricing model.
     *
     * @return model name (e.g., {@code "BLACK_SCHOLES_MERTON"})
     */
    String getModelName();

    /**
     * Calculates the fair theoretical value for the given European option.
     *
     * @param option non-null option contract to price
     * @return computed pricing output containing fair price, {@code d1}, and {@code d2}
     */
    PricingOutput price(Option option);
}
