package com.panamamatrix.pricing;

import com.panamamatrix.exception.InvalidOptionException;

import java.util.Objects;

/**
 * Abstract base class representing a European option contract.
 *
 * <p><strong>OOP Concepts Demonstrated:</strong>
 * <ul>
 *   <li><strong>Abstraction:</strong> Cannot be instantiated directly because a
 *       generic option has no payoff rule until specialized as a call or put.</li>
 *   <li><strong>Encapsulation:</strong> All fields are {@code private final}
 *       (immutable) and validated inside the constructor, preventing invalid state.</li>
 *   <li><strong>Inheritance:</strong> Implements {@link FinancialInstrument} and
 *       shares common attributes and validation with {@link CallOption} and {@link PutOption}.</li>
 *   <li><strong>Constructors:</strong> Overloaded constructors support both
 *       dividend-paying and zero-dividend options via constructor chaining ({@code this(...)}).</li>
 *   <li><strong>Method Overriding &amp; Template Method:</strong> Overrides
 *       {@link #calculateIntrinsicValue()} by delegating to the abstract
 *       {@link #calculatePayoff(double)} implemented by subclasses.</li>
 * </ul>
 */
public abstract class Option implements FinancialInstrument {

    private final String symbol;
    private final double spotPrice;
    private final double strikePrice;
    private final double timeToMaturityYears;
    private final double riskFreeRate;
    private final double volatility;
    private final double dividendYield;

    /**
     * Full constructor initializing and validating all European option parameters.
     *
     * @param symbol              non-blank underlying ticker symbol (trimmed)
     * @param spotPrice           current underlying price ({@code > 0})
     * @param strikePrice         contract exercise price ({@code > 0})
     * @param timeToMaturityYears time to expiration in years ({@code >= 0})
     * @param riskFreeRate        annualized continuously compounded risk-free rate (finite)
     * @param volatility          annualized implied volatility ({@code 0 < sigma <= 10.0})
     * @param dividendYield       annualized continuous dividend yield (finite)
     * @throws InvalidOptionException if any parameter violates domain invariants
     */
    protected Option(
            String symbol,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility,
            double dividendYield
    ) {
        if (symbol == null || symbol.isBlank()) {
            throw new InvalidOptionException("symbol must not be null or blank");
        }
        PricingInputValidator.requirePositiveFinite("spotPrice", spotPrice);
        PricingInputValidator.requirePositiveFinite("strikePrice", strikePrice);
        PricingInputValidator.requireNonNegativeFinite("timeToMaturityYears", timeToMaturityYears);
        PricingInputValidator.requireFinite("riskFreeRate", riskFreeRate);
        PricingInputValidator.requirePositiveFinite("volatility", volatility);
        if (volatility > PricingInputValidator.MAX_VOLATILITY) {
            throw new InvalidOptionException(
                    "volatility must be <= " + PricingInputValidator.MAX_VOLATILITY + ", got: " + volatility);
        }
        PricingInputValidator.requireFinite("dividendYield", dividendYield);

        this.symbol = symbol.trim();
        this.spotPrice = spotPrice;
        this.strikePrice = strikePrice;
        this.timeToMaturityYears = timeToMaturityYears;
        this.riskFreeRate = riskFreeRate;
        this.volatility = volatility;
        this.dividendYield = dividendYield;
    }

    /**
     * Convenience constructor for non-dividend-paying options ({@code dividendYield = 0.0}).
     *
     * @param symbol              non-blank underlying ticker symbol
     * @param spotPrice           current underlying price ({@code > 0})
     * @param strikePrice         contract exercise price ({@code > 0})
     * @param timeToMaturityYears time to expiration in years ({@code >= 0})
     * @param riskFreeRate        annualized risk-free rate
     * @param volatility          annualized volatility ({@code 0 < sigma <= 10.0})
     */
    protected Option(
            String symbol,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility
    ) {
        this(symbol, spotPrice, strikePrice, timeToMaturityYears, riskFreeRate, volatility, 0.0);
    }

    /**
     * Returns the option direction ({@link OptionType#CALL} or {@link OptionType#PUT}).
     *
     * @return option type defined by the concrete subclass
     */
    public abstract OptionType getOptionType();

    /**
     * Computes the expiration payoff given a hypothetical terminal underlying price.
     *
     * @param terminalSpotPrice underlying asset price at maturity ({@code >= 0}, finite)
     * @return non-negative option payoff at expiration
     * @throws InvalidOptionException if {@code terminalSpotPrice} is negative or non-finite
     */
    public abstract double calculatePayoff(double terminalSpotPrice);

    /**
     * Indicates whether exercising this option at the current spot price yields positive value.
     *
     * @return {@code true} if strictly in the money
     */
    public boolean isInTheMoney() {
        return calculateIntrinsicValue() > 0.0;
    }

    @Override
    public String getSymbol() {
        return symbol;
    }

    @Override
    public double getSpotPrice() {
        return spotPrice;
    }

    public double getStrikePrice() {
        return strikePrice;
    }

    @Override
    public double getTimeToMaturityYears() {
        return timeToMaturityYears;
    }

    public double getRiskFreeRate() {
        return riskFreeRate;
    }

    public double getVolatility() {
        return volatility;
    }

    public double getDividendYield() {
        return dividendYield;
    }

    @Override
    public String getInstrumentCategory() {
        return "EUROPEAN_OPTION";
    }

    @Override
    public double calculateIntrinsicValue() {
        // Template Method: delegates to subclass payoff formula at current spot price.
        return calculatePayoff(spotPrice);
    }

    /**
     * Shared validation helper for terminal underlying prices used by subclasses.
     *
     * @param terminalSpotPrice underlying asset price at maturity
     */
    protected static void validateTerminalPrice(double terminalSpotPrice) {
        PricingInputValidator.requireNonNegativeFinite("terminalSpotPrice", terminalSpotPrice);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Option option = (Option) other;
        return Double.compare(option.spotPrice, spotPrice) == 0
                && Double.compare(option.strikePrice, strikePrice) == 0
                && Double.compare(option.timeToMaturityYears, timeToMaturityYears) == 0
                && Double.compare(option.riskFreeRate, riskFreeRate) == 0
                && Double.compare(option.volatility, volatility) == 0
                && Double.compare(option.dividendYield, dividendYield) == 0
                && symbol.equals(option.symbol);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                getClass(),
                symbol,
                spotPrice,
                strikePrice,
                timeToMaturityYears,
                riskFreeRate,
                volatility,
                dividendYield
        );
    }

    @Override
    public String toString() {
        return getOptionType() + "Option{"
                + "symbol='" + symbol + '\''
                + ", spot=" + spotPrice
                + ", strike=" + strikePrice
                + ", maturityYears=" + timeToMaturityYears
                + ", rate=" + riskFreeRate
                + ", volatility=" + volatility
                + ", dividendYield=" + dividendYield
                + '}';
    }
}
