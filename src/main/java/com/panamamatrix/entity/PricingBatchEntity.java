package com.panamamatrix.entity;

import com.panamamatrix.pricing.EngineType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity mapped to the {@code pricing_batches} table (Flyway V1).
 */
@Entity
@Table(name = "pricing_batches")
public class PricingBatchEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "batch_name", nullable = false, length = 120)
    private String batchName;

    @Enumerated(EnumType.STRING)
    @Column(name = "engine_type", nullable = false, length = 20)
    private EngineType engineType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BatchStatus status;

    @Column(name = "total_contracts", nullable = false)
    private int totalContracts;

    @Column(name = "compute_duration_ns", nullable = false)
    private long computeDurationNs;

    @Column(name = "persist_duration_ms", nullable = false)
    private long persistDurationMs;

    @Column(name = "off_heap_bytes_allocated", nullable = false)
    private long offHeapBytesAllocated;

    @Column(name = "persisted_items", nullable = false)
    private boolean persistedItems;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    protected PricingBatchEntity() {
        // Required by JPA
    }

    public PricingBatchEntity(
            String batchName,
            EngineType engineType,
            BatchStatus status,
            int totalContracts,
            long computeDurationNs,
            long persistDurationMs,
            long offHeapBytesAllocated,
            boolean persistedItems
    ) {
        this.batchName = batchName;
        this.engineType = engineType;
        this.status = status;
        this.totalContracts = totalContracts;
        this.computeDurationNs = computeDurationNs;
        this.persistDurationMs = persistDurationMs;
        this.offHeapBytesAllocated = offHeapBytesAllocated;
        this.persistedItems = persistedItems;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getBatchName() {
        return batchName;
    }

    public EngineType getEngineType() {
        return engineType;
    }

    public BatchStatus getStatus() {
        return status;
    }

    public int getTotalContracts() {
        return totalContracts;
    }

    public long getComputeDurationNs() {
        return computeDurationNs;
    }

    public long getPersistDurationMs() {
        return persistDurationMs;
    }

    public long getOffHeapBytesAllocated() {
        return offHeapBytesAllocated;
    }

    public boolean isPersistedItems() {
        return persistedItems;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
