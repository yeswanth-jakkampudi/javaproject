package com.panamamatrix.pricing;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HeapBlackScholesEngineTest {

    private final HeapBlackScholesEngine engine = new HeapBlackScholesEngine();

    @Test
    void priceSingleMatchesMathKernel() {
        OptionContract contract = OptionContract.withoutDividend(OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20);

        PricingOutput result = engine.priceSingle(contract);

        assertThat(result).isEqualTo(BlackScholesMath.price(contract));
    }

    @Test
    void priceBatchMatchesSinglePricesAndReportsZeroOffHeapBytes() {
        List<OptionContract> contracts = List.of(
                OptionContract.withoutDividend(OptionType.CALL, 100.0, 95.0, 0.5, 0.04, 0.22),
                OptionContract.withoutDividend(OptionType.PUT, 100.0, 105.0, 1.0, 0.05, 0.18)
        );

        BatchPricingOutput batch = engine.priceBatch(contracts, ExecutionMode.CONFINED);

        assertThat(batch.engineType()).isEqualTo(EngineType.HEAP);
        assertThat(batch.offHeapBytesAllocated()).isZero();
        assertThat(batch.computeDurationNs()).isGreaterThanOrEqualTo(0L);
        assertThat(batch.results()).containsExactly(
                BlackScholesMath.price(contracts.get(0)),
                BlackScholesMath.price(contracts.get(1))
        );
    }

    @Test
    void priceBatchHandlesEmptyList() {
        BatchPricingOutput batch = engine.priceBatch(List.of(), ExecutionMode.CONFINED);

        assertThat(batch.results()).isEmpty();
        assertThat(batch.offHeapBytesAllocated()).isZero();
    }

    @Test
    void priceBatchRejectsNullListAndNullElementsWithClearContext() {
        assertThatThrownBy(() -> engine.priceBatch(null, ExecutionMode.CONFINED))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("contracts");

        List<OptionContract> withNull = Arrays.asList(
                OptionContract.withoutDividend(OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20),
                null
        );
        assertThatThrownBy(() -> engine.priceBatch(withNull, ExecutionMode.CONFINED))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("index 1");
    }
}
