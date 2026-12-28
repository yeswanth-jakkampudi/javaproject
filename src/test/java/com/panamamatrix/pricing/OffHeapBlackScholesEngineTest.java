package com.panamamatrix.pricing;

import com.panamamatrix.config.PanamaProperties;
import com.panamamatrix.exception.MemoryLimitExceededException;
import com.panamamatrix.memory.OffHeapMemoryGuard;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class OffHeapBlackScholesEngineTest {

    private final PanamaProperties properties =
            new PanamaProperties(1000, 100, 1024L * 1024L, false, "");
    private final OffHeapMemoryGuard guard = new OffHeapMemoryGuard(properties);
    private final OffHeapBlackScholesEngine offHeapEngine = new OffHeapBlackScholesEngine(properties, guard);
    private final HeapBlackScholesEngine heapEngine = new HeapBlackScholesEngine();

    @Test
    void describesEngineAsAvailable() {
        EngineDescriptor descriptor = offHeapEngine.describe();
        assertThat(descriptor.engineType()).isEqualTo(EngineType.OFF_HEAP);
        assertThat(descriptor.available()).isTrue();
        assertThat(descriptor.unavailableReason()).isNull();
    }

    @Test
    void confinedBatchMatchesHeapEngineIncludingDividendsAndExpiredOptions() {
        List<OptionContract> contracts = List.of(
                OptionContract.withoutDividend(OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20),
                OptionContract.withoutDividend(OptionType.PUT, 42.0, 40.0, 0.5, 0.10, 0.20),
                new OptionContract(OptionType.CALL, 120.0, 110.0, 1.5, 0.04, 0.25, 0.03),
                OptionContract.withoutDividend(OptionType.CALL, 120.0, 100.0, 0.0, 0.05, 0.20)
        );

        BatchPricingOutput heapBatch = heapEngine.priceBatch(contracts, ExecutionMode.CONFINED);
        BatchPricingOutput offHeapBatch = offHeapEngine.priceBatch(contracts, ExecutionMode.CONFINED);

        assertThat(offHeapBatch.engineType()).isEqualTo(EngineType.OFF_HEAP);
        assertThat(offHeapBatch.offHeapBytesAllocated()).isEqualTo(contracts.size() * 10L * Double.BYTES);
        assertThat(offHeapBatch.results()).hasSize(contracts.size());

        for (int i = 0; i < contracts.size(); i++) {
            PricingOutput expected = heapBatch.results().get(i);
            PricingOutput actual = offHeapBatch.results().get(i);
            assertThat(actual.expired()).isEqualTo(expected.expired());
            assertThat(actual.price()).isCloseTo(expected.price(), within(1e-12));
            if (expected.expired()) {
                assertThat(actual.d1()).isNaN();
                assertThat(actual.d2()).isNaN();
            } else {
                assertThat(actual.d1()).isCloseTo(expected.d1(), within(1e-12));
                assertThat(actual.d2()).isCloseTo(expected.d2(), within(1e-12));
            }
        }
    }

    @Test
    void sharedParallelBatchMatchesHeapEngine() {
        List<OptionContract> contracts = List.of(
                OptionContract.withoutDividend(OptionType.CALL, 100.0, 95.0, 0.5, 0.04, 0.22),
                OptionContract.withoutDividend(OptionType.PUT, 100.0, 105.0, 1.0, 0.05, 0.18),
                OptionContract.withoutDividend(OptionType.CALL, 80.0, 100.0, 0.25, 0.03, 0.30),
                OptionContract.withoutDividend(OptionType.PUT, 130.0, 100.0, 2.0, 0.06, 0.15)
        );

        BatchPricingOutput heapBatch = heapEngine.priceBatch(contracts, ExecutionMode.CONFINED);
        BatchPricingOutput parallelBatch = offHeapEngine.priceBatch(contracts, ExecutionMode.SHARED_PARALLEL);

        assertThat(parallelBatch.results()).containsExactlyElementsOf(heapBatch.results());
        assertThat(parallelBatch.offHeapBytesAllocated()).isEqualTo(contracts.size() * 10L * Double.BYTES);
    }

    @Test
    void emptyBatchSkipsOffHeapAllocation() {
        BatchPricingOutput batch = offHeapEngine.priceBatch(List.of(), ExecutionMode.CONFINED);

        assertThat(batch.results()).isEmpty();
        assertThat(batch.offHeapBytesAllocated()).isZero();
        assertThat(batch.computeDurationNs()).isZero();
    }

    @Test
    void singleContractPricingMatchesMathKernel() {
        OptionContract contract = OptionContract.withoutDividend(OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20);

        PricingOutput result = offHeapEngine.priceSingle(contract);

        assertThat(result).isEqualTo(BlackScholesMath.price(contract));
    }

    @Test
    void enforcesMaxOffHeapByteBudget() {
        PanamaProperties tightProps = new PanamaProperties(1000, 100, 100L, false, "");
        OffHeapBlackScholesEngine tightEngine =
                new OffHeapBlackScholesEngine(tightProps, new OffHeapMemoryGuard(tightProps));

        List<OptionContract> contracts = List.of(
                OptionContract.withoutDividend(OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20),
                OptionContract.withoutDividend(OptionType.PUT, 100.0, 100.0, 1.0, 0.05, 0.20)
        );

        assertThatThrownBy(() -> tightEngine.priceBatch(contracts, ExecutionMode.CONFINED))
                .isInstanceOf(MemoryLimitExceededException.class);
    }

    @Test
    void cleansUpOnExceptionDuringBatchCopy() {
        List<OptionContract> contracts = Arrays.asList(
                OptionContract.withoutDividend(OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20),
                null
        );

        assertThatThrownBy(() -> offHeapEngine.priceBatch(contracts, ExecutionMode.CONFINED))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("index 1");
    }
}
