package com.panamamatrix.pricing;

import java.util.List;

/**
 * Batch pricing output bundled with execution timing and off-heap byte metrics.
 */
public record BatchPricingOutput(
        EngineType engineType,
        List<PricingOutput> results,
        long computeDurationNs,
        long offHeapBytesAllocated
) {
    public BatchPricingOutput {
        results = List.copyOf(results);
    }
}
