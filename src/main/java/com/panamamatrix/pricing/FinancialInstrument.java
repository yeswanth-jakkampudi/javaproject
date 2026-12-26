package com.panamamatrix.pricing;

/**
 * Contract representing any financial instrument that can be modeled, inspected,
 * and evaluated for intrinsic value in PanamaMatrix.
 *
 * <p><strong>OOP Concepts Demonstrated:</strong>
 * <ul>
 *   <li><strong>Interface:</strong> Defines <em>what</em> an instrument can do
 *       without dictating <em>how</em> it is stored or calculated.</li>
 *   <li><strong>Abstraction:</strong> Hides instrument-specific math behind a
 *       small, unified API so services can treat diverse instruments uniformly.</li>
 *   <li><strong>SOLID (ISP):</strong> Contains only essential operations shared
 *       by all instruments (Interface Segregation Principle).</li>
 * </ul>
 */
public interface FinancialInstrument {

    /**
     * Returns the ticker or identifier symbol of the underlying asset (e.g., {@code AAPL}).
     *
     * @return non-blank instrument symbol
     */
    String getSymbol();

    /**
     * Returns the current market price of the underlying asset.
     *
     * @return spot price strictly greater than zero
     */
    double getSpotPrice();

    /**
     * Returns the remaining time until contract expiration, expressed in years.
     *
     * @return time to maturity strictly greater than zero
     */
    double getTimeToMaturityYears();

    /**
     * Returns a human-readable category label such as {@code "EUROPEAN_OPTION"}.
     *
     * @return instrument category name
     */
    String getInstrumentCategory();

    /**
     * Calculates the immediate exercise (intrinsic) value at the current spot price.
     *
     * @return non-negative intrinsic value
     */
    double calculateIntrinsicValue();
}
