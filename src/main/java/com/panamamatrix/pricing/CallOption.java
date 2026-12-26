package com.panamamatrix.pricing;

/**
 * Concrete European Call option granting the right (not obligation) to
 * <strong>buy</strong> the underlying asset at {@link #getStrikePrice()} at maturity.
 *
 * <p>Payoff formula: {@code max(S_T - K, 0)}
 *
 * <p><strong>OOP Concepts Demonstrated:</strong> Inheritance ({@code extends Option}),
 * constructor chaining ({@code super(...)}), and method overriding
 * ({@link #getOptionType()}, {@link #calculatePayoff(double)}).
 */
public final class CallOption extends Option {

    /**
     * Creates a European Call option with an explicit continuous dividend yield.
     *
     * @param symbol              non-blank underlying ticker symbol
     * @param spotPrice           current underlying price ({@code > 0})
     * @param strikePrice         exercise price ({@code > 0})
     * @param timeToMaturityYears time to expiration in years ({@code > 0})
     * @param riskFreeRate        annualized risk-free interest rate
     * @param volatility          annualized volatility ({@code 0 < sigma <= 10.0})
     * @param dividendYield       annualized continuous dividend yield
     */
    public CallOption(
            String symbol,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility,
            double dividendYield
    ) {
        super(symbol, spotPrice, strikePrice, timeToMaturityYears, riskFreeRate, volatility, dividendYield);
    }

    /**
     * Creates a non-dividend-paying European Call option ({@code dividendYield = 0.0}).
     *
     * @param symbol              non-blank underlying ticker symbol
     * @param spotPrice           current underlying price ({@code > 0})
     * @param strikePrice         exercise price ({@code > 0})
     * @param timeToMaturityYears time to expiration in years ({@code > 0})
     * @param riskFreeRate        annualized risk-free interest rate
     * @param volatility          annualized volatility ({@code 0 < sigma <= 10.0})
     */
    public CallOption(
            String symbol,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility
    ) {
        super(symbol, spotPrice, strikePrice, timeToMaturityYears, riskFreeRate, volatility);
    }

    @Override
    public OptionType getOptionType() {
        return OptionType.CALL;
    }

    @Override
    public double calculatePayoff(double terminalSpotPrice) {
        validateTerminalPrice(terminalSpotPrice);
        return Math.max(terminalSpotPrice - getStrikePrice(), 0.0);
    }
}
