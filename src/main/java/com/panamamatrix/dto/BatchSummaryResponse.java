package com.panamamatrix.dto;

import com.panamamatrix.entity.BatchStatus;
import com.panamamatrix.entity.PricingBatchEntity;
import com.panamamatrix.pricing.EngineType;

import java.time.Instant;
import java.util.UUID;

/**
 * Summary REST response for persisted pricing batch metadata.
 */
public record BatchSummaryResponse(
        UUID id,
        String batchName,
        EngineType engineType,
        BatchStatus status,
        int totalContracts,
        long computeDurationNs,
        long persistDurationMs,
        long offHeapBytesAllocated,
        boolean persistedItems,
        Instant createdAt
) {
    public static BatchSummaryResponse from(PricingBatchEntity entity) {
        return new BatchSummaryResponse(
                entity.getId(),
                entity.getBatchName(),
                entity.getEngineType(),
                entity.getStatus(),
                entity.getTotalContracts(),
                entity.getComputeDurationNs(),
                entity.getPersistDurationMs(),
                entity.getOffHeapBytesAllocated(),
                entity.isPersistedItems(),
                entity.getCreatedAt()
        );
    }
}
