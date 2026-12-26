package com.panamamatrix.pricing;

import com.panamamatrix.exception.InvalidOptionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class BlackScholesMathTest {

    @Test
    void matchesHullTextbookCallAndPutPrices() {
        // John Hull, Options, Futures, and Other Derivatives: S=42, K=40, T=0.5, r=0.10, sigma=0.20
        PricingOutput call = BlackScholesMath.priceCall(42.0, 40.0, 0.10, 0.20, 0.5);
        PricingOutput put = BlackScholesMath.pricePut(42.0, 40.0, 0.10, 0.20, 0.5);

        assertThat(call.expired()).isFalse();
        assertThat(put.expired()).isFalse();
        assertThat(call.price()).isCloseTo(4.7594, within(1e-3));
        assertThat(put.price()).isCloseTo(0.8086, within(1e-3));
    }

    @Test
    void matchesAtTheMoneyOneYearBenchmark() {
        PricingOutput call = BlackScholesMath.priceCall(100.0, 100.0, 0.05, 0.20, 1.0);
        PricingOutput put = BlackScholesMath.pricePut(100.0, 100.0, 0.05, 0.20, 1.0);

        assertThat(call.price()).isPositive().isCloseTo(10.4506, within(1e-3));
        assertThat(put.price()).isPositive().isCloseTo(5.5735, within(1e-3));
        assertThat(call.d1()).isCloseTo(0.35, within(1e-12));
        assertThat(call.d2()).isCloseTo(0.15, within(1e-12));
    }

    @Test
    void activeOptionPricesArePositiveAndRespectIntrinsicLowerBounds() {
        double spot = 110.0;
        double strike = 100.0;
        double rate = 0.05;
        double vol = 0.25;
        double maturity = 0.75;

        double callPrice = BlackScholesMath.priceCall(spot, strike, rate, vol, maturity).price();
        double putPrice = BlackScholesMath.pricePut(spot, strike, rate, vol, maturity).price();
        double discountedStrike = strike * Math.exp(-rate * maturity);

        assertThat(callPrice).isPositive().isGreaterThanOrEqualTo(Math.max(spot - discountedStrike, 0.0));
        assertThat(putPrice).isPositive().isGreaterThanOrEqualTo(Math.max(discountedStrike - spot, 0.0));
    }

    @Test
    void higherVolatilityIncreasesBothCallAndPutPrices() {
        double lowVolCall = BlackScholesMath.priceCall(100.0, 100.0, 0.05, 0.10, 1.0).price();
        double highVolCall = BlackScholesMath.priceCall(100.0, 100.0, 0.05, 0.40, 1.0).price();
        double lowVolPut = BlackScholesMath.pricePut(100.0, 100.0, 0.05, 0.10, 1.0).price();
        double highVolPut = BlackScholesMath.pricePut(100.0, 100.0, 0.05, 0.40, 1.0).price();

        assertThat(highVolCall).isGreaterThan(lowVolCall);
        assertThat(highVolPut).isGreaterThan(lowVolPut);
    }

    @Test
    void zeroTimeToExpiryReturnsExactIntrinsicPayoff() {
        PricingOutput itmCall = BlackScholesMath.priceCall(120.0, 100.0, 0.05, 0.20, 0.0);
        PricingOutput otmCall = BlackScholesMath.priceCall(80.0, 100.0, 0.05, 0.20, 0.0);
        PricingOutput atmCall = BlackScholesMath.priceCall(100.0, 100.0, 0.05, 0.20, 0.0);
        PricingOutput itmPut = BlackScholesMath.pricePut(85.0, 100.0, 0.05, 0.20, 0.0);
        PricingOutput otmPut = BlackScholesMath.pricePut(115.0, 100.0, 0.05, 0.20, 0.0);

        assertThat(itmCall.expired()).isTrue();
        assertThat(itmCall.price()).isCloseTo(20.0, within(1e-12));
        assertThat(itmCall.d1()).isNaN();
        assertThat(itmCall.d2()).isNaN();

        assertThat(otmCall.expired()).isTrue();
        assertThat(otmCall.price()).isZero();
        assertThat(atmCall.price()).isZero();

        assertThat(itmPut.expired()).isTrue();
        assertThat(itmPut.price()).isCloseTo(15.0, within(1e-12));
        assertThat(otmPut.price()).isZero();

        // Put-call parity still holds at expiry: C - P = S - K
        assertThat(itmCall.price() - otmPut.price()).isCloseTo(20.0, within(1e-12));
    }

    @Test
    void satisfiesPutCallParityWithDividends() {
        double spot = 120.0;
        double strike = 110.0;
        double maturity = 1.5;
        double rate = 0.04;
        double vol = 0.25;
        double dividend = 0.03;

        PricingOutput call = BlackScholesMath.price(
                OptionType.CALL, spot, strike, maturity, rate, vol, dividend);
        PricingOutput put = BlackScholesMath.price(
                OptionType.PUT, spot, strike, maturity, rate, vol, dividend);

        double expectedDiff = spot * Math.exp(-dividend * maturity) - strike * Math.exp(-rate * maturity);
        assertThat(call.price() - put.price()).isCloseTo(expectedDiff, within(1e-11));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -50.0, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidSpotPrice(double badSpot) {
        assertThatThrownBy(() -> BlackScholesMath.priceCall(badSpot, 100.0, 0.05, 0.20, 1.0))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("spotPrice");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -10.0, Double.NaN, Double.NEGATIVE_INFINITY})
    void rejectsInvalidStrikePrice(double badStrike) {
        assertThatThrownBy(() -> BlackScholesMath.pricePut(100.0, badStrike, 0.05, 0.20, 1.0))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("strikePrice");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.2, 10.1, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidVolatility(double badVolatility) {
        assertThatThrownBy(() -> BlackScholesMath.priceCall(100.0, 100.0, 0.05, badVolatility, 1.0))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("volatility");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, -1.0, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsNegativeOrNonFiniteTimeToExpiry(double badTime) {
        assertThatThrownBy(() -> BlackScholesMath.priceCall(100.0, 100.0, 0.05, 0.20, badTime))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("timeToMaturityYears");
    }

    @Test
    void rejectsInvalidRateDividendAndNullInputs() {
        assertThatThrownBy(() -> BlackScholesMath.priceCall(100.0, 100.0, Double.NaN, 0.20, 1.0))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("riskFreeRate");
        assertThatThrownBy(() -> BlackScholesMath.price(
                OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20, Double.POSITIVE_INFINITY))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("dividendYield");
        assertThatThrownBy(() -> BlackScholesMath.price(
                null, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("optionType");
        assertThatThrownBy(() -> BlackScholesMath.price(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void handlesDeepOutOfTheMoneyAndDeepInTheMoneyOptions() {
        PricingOutput deepOtmCall = BlackScholesMath.priceCall(20.0, 200.0, 0.05, 0.15, 0.25);
        PricingOutput deepItmCall = BlackScholesMath.priceCall(200.0, 20.0, 0.05, 0.15, 0.25);

        assertThat(deepOtmCall.price()).isCloseTo(0.0, within(1e-12));
        double intrinsicPv = 200.0 - 20.0 * Math.exp(-0.05 * 0.25);
        assertThat(deepItmCall.price()).isCloseTo(intrinsicPv, within(1e-9));
    }
}
