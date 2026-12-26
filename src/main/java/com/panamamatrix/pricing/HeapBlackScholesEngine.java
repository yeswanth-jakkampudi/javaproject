package com.panamamatrix.pricing;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Reference baseline pricing engine executing purely on standard JVM heap objects.
 */
@Component
public class HeapBlackScholesEngine implements PricingEngine {

    @Override
    public EngineType engineType() {
        return EngineType.HEAP;
    }

    @Override
    public EngineDescriptor describe() {
        return new EngineDescriptor(
                EngineType.HEAP,
                true,
                "Pure Java JVM-heap Black-Scholes-Merton reference baseline",
                null
        );
    }

    @Override
    public PricingOutput priceSingle(OptionContract contract) {
        return BlackScholesMath.price(contract);
    }

    @Override
    public BatchPricingOutput priceBatch(List<OptionContract> contracts, ExecutionMode mode) {
        long startNs = System.nanoTime();

        List<PricingOutput> results = new ArrayList<>(contracts.size());
        for (OptionContract contract : contracts) {
            results.add(BlackScholesMath.price(contract));
        }

        long elapsedNs = System.nanoTime() - startNs;
        return new BatchPricingOutput(EngineType.HEAP, results, elapsedNs, 0L);
    }
}
