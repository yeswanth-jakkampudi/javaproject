package com.panamamatrix.dto;

import com.panamamatrix.pricing.EngineDescriptor;
import com.panamamatrix.pricing.EngineType;

/**
 * REST response payload representing a pricing engine backend in {@code GET /api/v1/engines}.
 */
public record EngineInfoResponse(
        EngineType engineType,
        boolean available,
        String description,
        String unavailableReason
) {
    public static EngineInfoResponse from(EngineDescriptor descriptor) {
        return new EngineInfoResponse(
                descriptor.engineType(),
                descriptor.available(),
                descriptor.description(),
                descriptor.unavailableReason()
        );
    }
}
