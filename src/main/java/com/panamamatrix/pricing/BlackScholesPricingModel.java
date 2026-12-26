package com.panamamatrix.pricing;

import java.util.Objects;

/**
 * Black-Scholes-Merton implementation of {@link PricingModel}.
 *
 * <p>Delegates the numerical formula to {@link BlackScholesMath} so the math
 * kernel stays single-sourced across the OOP model, Heap engine, and upcoming
 * Week 2 Off-Heap (FFM) engine.
 *
 * <p>ASSUMPTION (confirm with mentor): Black-Scholes-Merton European Call/Put
 * pricing is the initial demonstrator model.
 */
public final class BlackScholesPricingModel implements PricingModel {

    public static final String MODEL_NAME = "BLACK_SCHOLES_MERTON";

    @Override
    public String getModelName() {
        return MODEL_NAME;
    }

    @Override
    public PricingOutput price(Option option) {
        Objects.requireNonNull(option, "option must not be null");
        return BlackScholesMath.price(
                option.getOptionType(),
                option.getSpotPrice(),
                option.getStrikePrice(),
                option.getTimeToMaturityYears(),
                option.getRiskFreeRate(),
                option.getVolatility(),
                option.getDividendYield()
        );
    }
}
