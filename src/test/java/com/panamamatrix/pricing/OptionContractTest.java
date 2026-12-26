package com.panamamatrix.pricing;

import com.panamamatrix.exception.InvalidOptionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OptionContractTest {

    @Test
    void withoutDividendSetsZeroDividendYield() {
        OptionContract contract = OptionContract.withoutDividend(
                OptionType.CALL, 100.0, 105.0, 0.5, 0.05, 0.20);

        assertThat(contract.dividendYield()).isZero();
        assertThat(contract.optionType()).isEqualTo(OptionType.CALL);
    }

    @Test
    void allowsZeroTimeToMaturityForExpiredOption() {
        OptionContract contract = OptionContract.withoutDividend(
                OptionType.CALL, 110.0, 100.0, 0.0, 0.05, 0.20);

        assertThat(contract.timeToMaturityYears()).isZero();
    }

    @Test
    void rejectsNullOptionType() {
        assertThatThrownBy(() -> new OptionContract(null, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("optionType");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidSpotPrice(double badSpot) {
        assertThatThrownBy(() -> OptionContract.withoutDividend(
                OptionType.CALL, badSpot, 100.0, 1.0, 0.05, 0.20))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("spotPrice");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -50.0, Double.NaN})
    void rejectsInvalidStrikePrice(double badStrike) {
        assertThatThrownBy(() -> OptionContract.withoutDividend(
                OptionType.PUT, 100.0, badStrike, 1.0, 0.05, 0.20))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("strikePrice");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, -0.5, Double.NaN, Double.NEGATIVE_INFINITY})
    void rejectsNegativeOrNonFiniteMaturity(double badMaturity) {
        assertThatThrownBy(() -> OptionContract.withoutDividend(
                OptionType.CALL, 100.0, 100.0, badMaturity, 0.05, 0.20))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("timeToMaturityYears");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.2, 10.1, Double.NaN})
    void rejectsInvalidVolatility(double badVolatility) {
        assertThatThrownBy(() -> OptionContract.withoutDividend(
                OptionType.CALL, 100.0, 100.0, 1.0, 0.05, badVolatility))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("volatility");
    }

    @Test
    void allowsNegativeRiskFreeRate() {
        OptionContract contract = OptionContract.withoutDividend(
                OptionType.CALL, 100.0, 100.0, 1.0, -0.01, 0.20);

        assertThat(contract.riskFreeRate()).isEqualTo(-0.01);
    }
}
