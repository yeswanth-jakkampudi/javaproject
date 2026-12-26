package com.panamamatrix.memory;

import java.lang.foreign.ValueLayout;

/**
 * Shared byte-layout specification for Structure-of-Arrays (SoA) off-heap matrices.
 *
 * <p>Uses Java 21 Foreign Function &amp; Memory (FFM) API preview layouts
 * ({@code --enable-preview}). Isolating all {@code java.lang.foreign.*} imports
 * inside the {@code memory} package keeps the rest of the application decoupled.
 */
public final class MemoryLayoutSpec {

    public static final ValueLayout.OfDouble DOUBLE_LAYOUT = ValueLayout.JAVA_DOUBLE;
    public static final ValueLayout.OfByte BYTE_LAYOUT = ValueLayout.JAVA_BYTE;

    /**
     * Columns per batch: 6 input double arrays (S, K, T, r, sigma, q),
     * 1 byte array (optionType), and 3 output double arrays (price, d1, d2).
     */
    public static final int DOUBLE_COLUMN_COUNT = 9;
    public static final long BYTES_PER_CONTRACT =
            (DOUBLE_COLUMN_COUNT * DOUBLE_LAYOUT.byteSize()) + BYTE_LAYOUT.byteSize();

    private MemoryLayoutSpec() {
    }

    /** Estimates total off-heap bytes needed for a batch of {@code contractCount} options. */
    public static long estimateBytesForBatch(int contractCount) {
        if (contractCount < 0) {
            throw new IllegalArgumentException("contractCount must be >= 0, got: " + contractCount);
        }
        return Math.multiplyExact((long) contractCount, BYTES_PER_CONTRACT);
    }
}
