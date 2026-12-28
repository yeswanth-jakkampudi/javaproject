package com.panamamatrix.pricing;

import com.panamamatrix.config.PanamaProperties;
import com.panamamatrix.exception.MemoryLimitExceededException;
import com.panamamatrix.memory.OffHeapMemoryGuard;
import com.panamamatrix.memory.OffHeapMemoryManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * Off-heap quantitative pricing engine backed by {@link OffHeapMemoryManager}
 * (Java 21 FFM API).
 *
 * <p>Stores only bulk numeric batch data in Structure-of-Arrays (SoA) off-heap
 * {@link MemorySegment}s where contiguous memory reduces GC pressure. Single-contract
 * requests skip off-heap allocation to avoid unnecessary native memory overhead,
 * while {@link HeapBlackScholesEngine} remains available as the baseline for
 * direct accuracy and performance comparison.
 */
@Component
public class OffHeapBlackScholesEngine implements PricingEngine {

    private static final Logger log = LoggerFactory.getLogger(OffHeapBlackScholesEngine.class);

    private static final double CALL_FLAG = 0.0;
    private static final double PUT_FLAG = 1.0;

    private final PanamaProperties properties;
    private final OffHeapMemoryGuard memoryGuard;

    public OffHeapBlackScholesEngine(PanamaProperties properties, OffHeapMemoryGuard memoryGuard) {
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
        this.memoryGuard = Objects.requireNonNull(memoryGuard, "memoryGuard must not be null");
    }

    @Override
    public EngineType engineType() {
        return EngineType.OFF_HEAP;
    }

    @Override
    public EngineDescriptor describe() {
        return new EngineDescriptor(
                EngineType.OFF_HEAP,
                true,
                "Java 21 FFM API off-heap Structure-of-Arrays (SoA) Black-Scholes-Merton engine",
                null
        );
    }

    /**
     * Prices a single contract directly on the stack/heap without allocating native
     * memory, avoiding unnecessary off-heap overhead for one-off requests.
     */
    @Override
    public PricingOutput priceSingle(OptionContract contract) {
        Objects.requireNonNull(contract, "contract must not be null");
        return BlackScholesMath.price(contract);
    }

    /**
     * Prices a batch of option contracts using Structure-of-Arrays (SoA) off-heap memory:
     * <ol>
     *   <li>Validates batch size and off-heap memory budget.</li>
     *   <li>Opens a confined or shared {@link OffHeapMemoryManager} inside {@code try-with-resources}.</li>
     *   <li>Writes numeric input columns into off-heap {@link MemorySegment}s.</li>
     *   <li>Reads inputs safely, computes Black-Scholes prices, and writes results to output segments.</li>
     *   <li>Copies results into immutable {@link PricingOutput} records before releasing the arena.</li>
     * </ol>
     */
    @Override
    public BatchPricingOutput priceBatch(List<OptionContract> contracts, ExecutionMode mode) {
        Objects.requireNonNull(contracts, "contracts must not be null");
        ExecutionMode resolvedMode = mode != null ? mode : ExecutionMode.CONFINED;

        int count = contracts.size();
        if (count == 0) {
            return new BatchPricingOutput(EngineType.OFF_HEAP, List.of(), 0L, 0L);
        }

        memoryGuard.validateBatchBudget(count);
        long requiredBytes = Math.multiplyExact((long) count, 10L * Double.BYTES);
        if (requiredBytes > properties.maxOffHeapBytes()) {
            throw new MemoryLimitExceededException(
                    "Off-heap SoA allocation of " + requiredBytes
                            + " bytes exceeds maxOffHeapBytes cap of " + properties.maxOffHeapBytes() + " bytes");
        }

        long startNs = System.nanoTime();
        long allocatedBytes;
        List<PricingOutput> results = new ArrayList<>(count);

        try (OffHeapMemoryManager memory = openManager(resolvedMode, properties.maxOffHeapBytes())) {
            // Allocate Structure-of-Arrays (SoA) input columns off-heap
            MemorySegment optionTypeFlags = memory.allocateDoubles(count);
            MemorySegment spots = memory.allocateDoubles(count);
            MemorySegment strikes = memory.allocateDoubles(count);
            MemorySegment maturities = memory.allocateDoubles(count);
            MemorySegment rates = memory.allocateDoubles(count);
            MemorySegment volatilities = memory.allocateDoubles(count);
            MemorySegment dividends = memory.allocateDoubles(count);

            // Allocate SoA output columns off-heap
            MemorySegment prices = memory.allocateDoubles(count);
            MemorySegment d1Values = memory.allocateDoubles(count);
            MemorySegment d2Values = memory.allocateDoubles(count);

            // Stage 1: Copy validated numeric inputs into off-heap memory
            for (int i = 0; i < count; i++) {
                OptionContract c = Objects.requireNonNull(contracts.get(i),
                        "contract at index " + i + " must not be null");
                memory.writeDouble(optionTypeFlags, i, c.optionType() == OptionType.CALL ? CALL_FLAG : PUT_FLAG);
                memory.writeDouble(spots, i, c.spotPrice());
                memory.writeDouble(strikes, i, c.strikePrice());
                memory.writeDouble(maturities, i, c.timeToMaturityYears());
                memory.writeDouble(rates, i, c.riskFreeRate());
                memory.writeDouble(volatilities, i, c.volatility());
                memory.writeDouble(dividends, i, c.dividendYield());
            }

            // Stage 2: Compute Black-Scholes prices directly from off-heap inputs into off-heap outputs
            if (resolvedMode == ExecutionMode.SHARED_PARALLEL) {
                IntStream.range(0, count).parallel().forEach(i ->
                        computeRow(memory, i, optionTypeFlags, spots, strikes, maturities,
                                rates, volatilities, dividends, prices, d1Values, d2Values));
            } else {
                for (int i = 0; i < count; i++) {
                    computeRow(memory, i, optionTypeFlags, spots, strikes, maturities,
                            rates, volatilities, dividends, prices, d1Values, d2Values);
                }
            }

            // Stage 3: Read calculated outputs back into immutable Java result objects
            for (int i = 0; i < count; i++) {
                double maturity = memory.readDouble(maturities, i);
                double price = memory.readDouble(prices, i);
                double d1 = memory.readDouble(d1Values, i);
                double d2 = memory.readDouble(d2Values, i);
                results.add(new PricingOutput(price, d1, d2, maturity == 0.0));
            }

            allocatedBytes = memory.getAllocatedBytes();
        } // Arena is closed automatically here, releasing all off-heap memory even if an exception occurred.

        long elapsedNs = System.nanoTime() - startNs;
        log.debug("Priced batch of {} contracts off-heap (mode={}) using {} bytes in {} ns",
                count, resolvedMode, allocatedBytes, elapsedNs);

        return new BatchPricingOutput(EngineType.OFF_HEAP, results, elapsedNs, allocatedBytes);
    }

    private OffHeapMemoryManager openManager(ExecutionMode mode, long maxBytes) {
        return switch (mode) {
            case CONFINED -> OffHeapMemoryManager.confined(maxBytes);
            case SHARED_PARALLEL -> OffHeapMemoryManager.shared(maxBytes);
        };
    }

    private void computeRow(
            OffHeapMemoryManager memory,
            int index,
            MemorySegment optionTypeFlags,
            MemorySegment spots,
            MemorySegment strikes,
            MemorySegment maturities,
            MemorySegment rates,
            MemorySegment volatilities,
            MemorySegment dividends,
            MemorySegment prices,
            MemorySegment d1Values,
            MemorySegment d2Values
    ) {
        OptionType optionType = (memory.readDouble(optionTypeFlags, index) == PUT_FLAG)
                ? OptionType.PUT
                : OptionType.CALL;
        double spot = memory.readDouble(spots, index);
        double strike = memory.readDouble(strikes, index);
        double maturity = memory.readDouble(maturities, index);
        double rate = memory.readDouble(rates, index);
        double volatility = memory.readDouble(volatilities, index);
        double dividend = memory.readDouble(dividends, index);

        PricingOutput output = BlackScholesMath.price(
                optionType, spot, strike, maturity, rate, volatility, dividend);

        memory.writeDouble(prices, index, output.price());
        memory.writeDouble(d1Values, index, output.d1());
        memory.writeDouble(d2Values, index, output.d2());
    }
}
