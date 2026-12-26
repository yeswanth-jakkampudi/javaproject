package com.panamamatrix.pricing;

import java.util.List;

/**
 * Strategy interface for interchangeable quantitative pricing engine backends.
 */
public interface PricingEngine {

    EngineType engineType();

    EngineDescriptor describe();

    PricingOutput priceSingle(OptionContract contract);

    BatchPricingOutput priceBatch(List<OptionContract> contracts, ExecutionMode mode);
}
