package com.panamamatrix.pricing;

import com.panamamatrix.exception.InvalidOptionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class OptionHierarchyTest {

    @Test
    void callOptionConstructorOverloadDefaultsDividendToZeroAndTrimsSymbol() {
        CallOption call = new CallOption("  AAPL  ", 150.0, 140.0, 0.5, 0.05, 0.25);

        assertThat(call.getSymbol()).isEqualTo("AAPL");
        assertThat(call.getSpotPrice()).isEqualTo(150.0);
        assertThat(call.getStrikePrice()).isEqualTo(140.0);
        assertThat(call.getTimeToMaturityYears()).isEqualTo(0.5);
        assertThat(call.getRiskFreeRate()).isEqualTo(0.05);
        assertThat(call.getVolatility()).isEqualTo(0.25);
        assertThat(call.getDividendYield()).isZero();
        assertThat(call.getOptionType()).isEqualTo(OptionType.CALL);
        assertThat(call.getInstrumentCategory()).isEqualTo("EUROPEAN_OPTION");
    }

    @Test
    void putOptionSupportsExplicitDividendYield() {
        PutOption put = new PutOption("MSFT", 300.0, 320.0, 1.0, 0.04, 0.22, 0.015);

        assertThat(put.getDividendYield()).isEqualTo(0.015);
        assertThat(put.getOptionType()).isEqualTo(OptionType.PUT);
    }

    @Test
    void callOptionCalculatesPayoffAndIntrinsicValue() {
        CallOption itmCall = new CallOption("AAPL", 120.0, 100.0, 1.0, 0.05, 0.20);
        CallOption otmCall = new CallOption("AAPL", 80.0, 100.0, 1.0, 0.05, 0.20);

        assertThat(itmCall.calculateIntrinsicValue()).isCloseTo(20.0, within(1e-12));
        assertThat(itmCall.isInTheMoney()).isTrue();
        assertThat(itmCall.calculatePayoff(135.0)).isCloseTo(35.0, within(1e-12));
        assertThat(itmCall.calculatePayoff(90.0)).isZero();

        assertThat(otmCall.calculateIntrinsicValue()).isZero();
        assertThat(otmCall.isInTheMoney()).isFalse();
    }

    @Test
    void putOptionCalculatesPayoffAndIntrinsicValue() {
        PutOption itmPut = new PutOption("AAPL", 85.0, 100.0, 1.0, 0.05, 0.20);
        PutOption otmPut = new PutOption("AAPL", 115.0, 100.0, 1.0, 0.05, 0.20);

        assertThat(itmPut.calculateIntrinsicValue()).isCloseTo(15.0, within(1e-12));
        assertThat(itmPut.isInTheMoney()).isTrue();
        assertThat(itmPut.calculatePayoff(70.0)).isCloseTo(30.0, within(1e-12));
        assertThat(itmPut.calculatePayoff(120.0)).isZero();

        assertThat(otmPut.calculateIntrinsicValue()).isZero();
        assertThat(otmPut.isInTheMoney()).isFalse();
    }

    @Test
    void polymorphismWorksThroughFinancialInstrumentInterface() {
        List<FinancialInstrument> instruments = List.of(
                new CallOption("SPY", 120.0, 100.0, 0.5, 0.04, 0.20),
                new PutOption("SPY", 80.0, 100.0, 0.5, 0.04, 0.20)
        );

        double totalIntrinsicValue = instruments.stream()
                .mapToDouble(FinancialInstrument::calculateIntrinsicValue)
                .sum();

        assertThat(totalIntrinsicValue).isCloseTo(40.0, within(1e-12));
    }

    @Test
    void equalityDistinguishesCallFromPutWithIdenticalTerms() {
        CallOption call1 = new CallOption("AAPL", 100.0, 100.0, 1.0, 0.05, 0.20);
        CallOption call2 = new CallOption("AAPL", 100.0, 100.0, 1.0, 0.05, 0.20);
        PutOption put = new PutOption("AAPL", 100.0, 100.0, 1.0, 0.05, 0.20);

        assertThat(call1).isEqualTo(call2);
        assertThat(call1.hashCode()).isEqualTo(call2.hashCode());
        assertThat(call1).isNotEqualTo(put);
        assertThat(call1.toString()).contains("CALLOption", "AAPL");
    }

    @Test
    void rejectsBlankSymbol() {
        assertThatThrownBy(() -> new CallOption("   ", 100.0, 100.0, 1.0, 0.05, 0.20))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("symbol");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -5.0, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidSpotPrice(double badSpot) {
        assertThatThrownBy(() -> new CallOption("AAPL", badSpot, 100.0, 1.0, 0.05, 0.20))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("spotPrice");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -10.0, 10.5, Double.NaN})
    void rejectsInvalidVolatility(double badVolatility) {
        assertThatThrownBy(() -> new PutOption("AAPL", 100.0, 100.0, 1.0, 0.05, badVolatility))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("volatility");
    }

    @ParameterizedTest
    @ValueSource(doubles = {-1.0, Double.NaN, Double.NEGATIVE_INFINITY})
    void rejectsInvalidTerminalPayoffPrice(double badTerminalPrice) {
        CallOption call = new CallOption("AAPL", 100.0, 100.0, 1.0, 0.05, 0.20);

        assertThatThrownBy(() -> call.calculatePayoff(badTerminalPrice))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("terminalSpotPrice");
    }
}
