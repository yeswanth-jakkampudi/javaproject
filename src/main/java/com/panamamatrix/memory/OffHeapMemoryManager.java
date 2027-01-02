package com.panamamatrix.memory;

import com.panamamatrix.exception.MemoryLimitExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.foreign.Arena;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SequenceLayout;
import java.lang.foreign.ValueLayout;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Safe off-heap memory manager built with the Java 21 Foreign Function &amp; Memory (FFM) API
 * (Third Preview, JEP 442).
 *
 * <p>Uses {@link Arena}, {@link MemorySegment}, and {@link MemoryLayout} to allocate,
 * read, write, and deterministically release native (off-heap) memory without ever using
 * {@code sun.misc.Unsafe}.
 *
 * <p>Always use inside a {@code try-with-resources} block so {@link #close()} is called
 * automatically and native memory is released deterministically:
 * <pre>{@code
 * try (OffHeapMemoryManager memory = OffHeapMemoryManager.confined(1024 * 1024)) {
 *     MemorySegment segment = memory.allocateDoubleArray(new double[]{100.0, 105.0, 110.0});
 *     double value = memory.readDouble(segment, 1);
 * }
 * }</pre>
 */
public final class OffHeapMemoryManager implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(OffHeapMemoryManager.class);

    private static final ValueLayout.OfDouble DOUBLE_LAYOUT = MemoryLayoutSpec.DOUBLE_LAYOUT;
    private static final long DOUBLE_BYTES = DOUBLE_LAYOUT.byteSize();

    private final Arena arena;
    private final long maxBytes;
    private final AtomicLong allocatedBytes = new AtomicLong(0L);
    private final AtomicBoolean closed = new AtomicBoolean(false);

    private OffHeapMemoryManager(Arena arena, long maxBytes) {
        if (maxBytes <= 0) {
            arena.close();
            throw new IllegalArgumentException("maxBytes must be > 0, got: " + maxBytes);
        }
        this.arena = Objects.requireNonNull(arena, "arena must not be null");
        this.maxBytes = maxBytes;
        log.debug("Initialized OffHeapMemoryManager with maxBytes={}", maxBytes);
    }

    /**
     * Creates a single-threaded manager backed by {@link Arena#ofConfined()}.
     * Best for fast, thread-local allocations with deterministic cleanup.
     */
    public static OffHeapMemoryManager confined(long maxBytes) {
        return new OffHeapMemoryManager(Arena.ofConfined(), maxBytes);
    }

    /**
     * Creates a thread-safe manager backed by {@link Arena#ofShared()}.
     * Use when multiple threads must read/write the same off-heap segments.
     */
    public static OffHeapMemoryManager shared(long maxBytes) {
        return new OffHeapMemoryManager(Arena.ofShared(), maxBytes);
    }

    /**
     * Builds a {@link SequenceLayout} describing a contiguous array of {@code count} doubles.
     */
    public static SequenceLayout doubleArrayLayout(int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("count must be > 0, got: " + count);
        }
        return MemoryLayout.sequenceLayout(count, DOUBLE_LAYOUT);
    }

    /**
     * Allocates zero-initialized off-heap memory sized for {@code count} 64-bit doubles.
     *
     * @param count number of {@code double} elements (must be {@code > 0})
     * @return a live {@link MemorySegment} bound to this manager's {@link Arena}
     * @throws IllegalStateException        if this manager has already been closed
     * @throws IllegalArgumentException     if {@code count <= 0}
     * @throws MemoryLimitExceededException if allocation would exceed {@code maxBytes}
     */
    public MemorySegment allocateDoubles(int count) {
        ensureOpen();
        SequenceLayout layout = doubleArrayLayout(count);
        long bytes = layout.byteSize();
        reserveBudget(bytes);
        MemorySegment segment;
        try {
            segment = arena.allocate(layout);
        } catch (Throwable t) {
            releaseBudget(bytes);
            throw t;
        }
        log.debug("Allocated {} doubles ({} bytes) off-heap", count, bytes);
        return segment;
    }

    /**
     * Allocates off-heap memory and copies {@code values} into it in a single step.
     *
     * @param values non-null, non-empty array of {@code double} values
     * @return a live {@link MemorySegment} containing the copied values
     */
    public MemorySegment allocateDoubleArray(double[] values) {
        ensureOpen();
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("values must not be null or empty");
        }
        long bytes = Math.multiplyExact((long) values.length, DOUBLE_BYTES);
        reserveBudget(bytes);
        MemorySegment segment;
        try {
            segment = arena.allocateArray(DOUBLE_LAYOUT, values);
        } catch (Throwable t) {
            releaseBudget(bytes);
            throw t;
        }
        log.debug("Allocated and copied {} doubles ({} bytes) off-heap", values.length, bytes);
        return segment;
    }

    /**
     * Allocates off-heap memory for a single 64-bit double initialized to {@code initialValue}.
     */
    public MemorySegment allocateSingleDouble(double initialValue) {
        ensureOpen();
        reserveBudget(DOUBLE_BYTES);
        MemorySegment segment;
        try {
            segment = arena.allocate(DOUBLE_LAYOUT, initialValue);
        } catch (Throwable t) {
            releaseBudget(DOUBLE_BYTES);
            throw t;
        }
        log.debug("Allocated single double ({} bytes) off-heap", DOUBLE_BYTES);
        return segment;
    }

    /**
     * Writes a {@code double} value at element {@code index} (0-based) inside {@code segment}.
     *
     * @throws IllegalStateException     if this manager or the segment's arena is closed
     * @throws IndexOutOfBoundsException if {@code index} is outside the segment bounds
     */
    public void writeDouble(MemorySegment segment, long index, double value) {
        ensureSegmentAccessible(segment);
        long elementCount = segment.byteSize() / DOUBLE_BYTES;
        if (index < 0 || index >= elementCount) {
            throw new IndexOutOfBoundsException(
                    "index " + index + " out of bounds for element count " + elementCount);
        }
        segment.setAtIndex(DOUBLE_LAYOUT, index, value);
    }

    /**
     * Reads a {@code double} value from element {@code index} (0-based) inside {@code segment}.
     *
     * @throws IllegalStateException     if this manager or the segment's arena is closed
     * @throws IndexOutOfBoundsException if {@code index} is outside the segment bounds
     */
    public double readDouble(MemorySegment segment, long index) {
        ensureSegmentAccessible(segment);
        long elementCount = segment.byteSize() / DOUBLE_BYTES;
        if (index < 0 || index >= elementCount) {
            throw new IndexOutOfBoundsException(
                    "index " + index + " out of bounds for element count " + elementCount);
        }
        return segment.getAtIndex(DOUBLE_LAYOUT, index);
    }

    /**
     * Bulk-copies all {@code double} elements from {@code values} into an existing {@code segment},
     * reusing already-allocated memory to avoid unnecessary native allocations.
     */
    public void writeAll(MemorySegment segment, double[] values) {
        ensureSegmentAccessible(segment);
        if (values == null) {
            throw new IllegalArgumentException("values must not be null");
        }
        long requiredBytes = Math.multiplyExact((long) values.length, DOUBLE_BYTES);
        if (requiredBytes > segment.byteSize()) {
            throw new IndexOutOfBoundsException(
                    "Array requires " + requiredBytes + " bytes but segment holds only " + segment.byteSize());
        }
        if (values.length > 0) {
            MemorySegment.copy(values, 0, segment, DOUBLE_LAYOUT, 0L, values.length);
        }
    }

    /**
     * Reads all {@code double} elements stored in {@code segment} back into a JVM {@code double[]}.
     */
    public double[] readAll(MemorySegment segment) {
        ensureSegmentAccessible(segment);
        return segment.toArray(DOUBLE_LAYOUT);
    }

    /** Returns the total bytes reserved from this manager so far (0 after {@link #close()}). */
    public long getAllocatedBytes() {
        return allocatedBytes.get();
    }

    /** Returns the configured maximum off-heap byte cap for this manager. */
    public long getMaxBytes() {
        return maxBytes;
    }

    /** Returns {@code true} if the underlying {@link Arena} is still alive and safe to access. */
    public boolean isOpen() {
        return !closed.get() && arena.scope().isAlive();
    }

    /**
     * Deterministically releases all off-heap memory allocated through this manager.
     * Calling {@code close()} more than once is safe (idempotent).
     */
    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            long released = allocatedBytes.getAndSet(0L);
            arena.close();
            log.debug("Closed OffHeapMemoryManager and released {} bytes off-heap", released);
        }
    }

    private void reserveBudget(long bytes) {
        long current;
        long updated;
        do {
            current = allocatedBytes.get();
            updated = Math.addExact(current, bytes);
            if (updated > maxBytes) {
                throw new MemoryLimitExceededException(
                        "Off-heap allocation of " + bytes + " bytes would exceed cap of "
                                + maxBytes + " bytes (currently allocated: " + current + " bytes)");
            }
        } while (!allocatedBytes.compareAndSet(current, updated));
    }

    private void releaseBudget(long bytes) {
        allocatedBytes.updateAndGet(current -> Math.max(0L, current - bytes));
    }

    private void ensureOpen() {
        if (!isOpen()) {
            throw new IllegalStateException("OffHeapMemoryManager is closed; cannot access or allocate memory.");
        }
    }

    private void ensureSegmentAccessible(MemorySegment segment) {
        ensureOpen();
        Objects.requireNonNull(segment, "segment must not be null");
        if (!segment.scope().isAlive()) {
            throw new IllegalStateException("MemorySegment has already been released and cannot be accessed.");
        }
    }
}
