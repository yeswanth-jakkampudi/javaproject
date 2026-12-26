package com.panamamatrix.pricing;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class BlackScholesPricingModelTest {

    private final PricingModel model = new BlackScholesPricingModel();

    @Test
    void reportsModelName() {
        assertThat(model.getModelName()).isEqualTo("BLACK_SCHOLES_MERTON");
    }

    @Test
    void pricesCallAndPutPolymorphicallyMatchingHullTextbook() {
        // John Hull textbook example: S=42, K=40, T=0.5, r=0.10, sigma=0.20
        Option call = new CallOption("HULL", 42.0, 40.0, 0.5, 0.10, 0.20);
        Option put = new PutOption("HULL", 42.0, 40.0, 0.5, 0.10, 0.20);

        assertThat(model.price(call).price()).isCloseTo(4.7594, within(1e-3));
        assertThat(model.price(put).price()).isCloseTo(0.8086, within(1e-3));
    }

    @Test
    void pricesExpiredOptionsAtIntrinsicValue() {
        Option expiredCall = new CallOption("AAPL", 125.0, 100.0, 0.0, 0.05, 0.20);
        Option expiredPut = new PutOption("AAPL", 75.0, 100.0, 0.0, 0.05, 0.20);

        PricingOutput callOutput = model.price(expiredCall);
        PricingOutput putOutput = model.price(expiredPut);

        assertThat(callOutput.expired()).isTrue();
        assertThat(callOutput.price()).isCloseTo(25.0, within(1e-12));
        assertThat(putOutput.expired()).isTrue();
        assertThat(putOutput.price()).isCloseTo(25.0, within(1e-12));
    }

    @Test
    void satisfiesPutCallParityThroughPricingModelInterface() {
        Option call = new CallOption("NVDA", 120.0, 110.0, 1.5, 0.04, 0.25, 0.03);
        Option put = new PutOption("NVDA", 120.0, 110.0, 1.5, 0.04, 0.25, 0.03);

        double callPrice = model.price(call).price();
        double putPrice = model.price(put).price();
        double expectedDiff = 120.0 * Math.exp(-0.03 * 1.5) - 110.0 * Math.exp(-0.04 * 1.5);

        assertThat(callPrice - putPrice).isCloseTo(expectedDiff, within(1e-11));
    }

    @Test
    void rejectsNullOption() {
        assertThatThrownBy(() -> model.price(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("option");
    }
}
