package com.panamamatrix.memory;

import com.panamamatrix.config.PanamaProperties;
import com.panamamatrix.exception.MemoryLimitExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;

/**
 * Enforces configured off-heap safety limits and verifies Java 21 FFM availability.
 *
 * <p>Works alongside {@link OffHeapMemoryManager} and {@code OffHeapBlackScholesEngine}
 * to enforce the memory safety boundary and verify Java 21 FFM preview flags.
 */
@Component
public class OffHeapMemoryGuard {

    private static final Logger log = LoggerFactory.getLogger(OffHeapMemoryGuard.class);

    private final PanamaProperties properties;

    public OffHeapMemoryGuard(PanamaProperties properties) {
        this.properties = properties;
    }

    public void validateBatchBudget(int contractCount) {
        if (contractCount > properties.maxBatchSize()) {
            throw new MemoryLimitExceededException(
                    "Batch size " + contractCount + " exceeds maxBatchSize " + properties.maxBatchSize());
        }
        long requiredBytes = MemoryLayoutSpec.estimateBytesForBatch(contractCount);
        if (requiredBytes > properties.maxOffHeapBytes()) {
            throw new MemoryLimitExceededException(
                    "Estimated off-heap allocation (" + requiredBytes
                            + " bytes) exceeds cap (" + properties.maxOffHeapBytes() + " bytes)");
        }
    }

    /**
     * Allocates, writes, reads, and deterministically releases one double off-heap
     * via {@link Arena#ofConfined()} to confirm Java 21 FFM preview flags are active.
     */
    public boolean verifyFfmAvailable() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment segment = arena.allocate(MemoryLayoutSpec.DOUBLE_LAYOUT);
            segment.set(MemoryLayoutSpec.DOUBLE_LAYOUT, 0, 42.0);
            boolean ok = segment.get(MemoryLayoutSpec.DOUBLE_LAYOUT, 0) == 42.0;
            log.debug("Java 21 FFM confined Arena smoke check passed={}", ok);
            return ok;
        }
    }
}
