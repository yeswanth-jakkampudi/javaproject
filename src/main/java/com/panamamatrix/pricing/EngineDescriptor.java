package com.panamamatrix.pricing;

/**
 * Metadata describing whether a pricing engine backend is available.
 */
public record EngineDescriptor(
        EngineType engineType,
        boolean available,
        String description,
        String unavailableReason
) {
}
