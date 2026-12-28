package com.panamamatrix.memory;

import com.panamamatrix.exception.MemoryLimitExceededException;
import org.junit.jupiter.api.Test;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.SequenceLayout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OffHeapMemoryManagerTest {

    @Test
    void allocatesWritesReadsAndReleasesDoubleSegment() {
        try (OffHeapMemoryManager manager = OffHeapMemoryManager.confined(1024)) {
            assertThat(manager.isOpen()).isTrue();
            assertThat(manager.getAllocatedBytes()).isZero();

            MemorySegment segment = manager.allocateDoubles(3);
            assertThat(segment.byteSize()).isEqualTo(24L);
            assertThat(manager.getAllocatedBytes()).isEqualTo(24L);

            manager.writeDouble(segment, 0, 100.0);
            manager.writeDouble(segment, 1, 105.5);
            manager.writeDouble(segment, 2, 110.25);

            assertThat(manager.readDouble(segment, 0)).isEqualTo(100.0);
            assertThat(manager.readDouble(segment, 1)).isEqualTo(105.5);
            assertThat(manager.readDouble(segment, 2)).isEqualTo(110.25);
            assertThat(manager.readAll(segment)).containsExactly(100.0, 105.5, 110.25);
        }
    }

    @Test
    void allocatesAndCopiesDoubleArrayAndSupportsReuse() {
        double[] initial = {42.0, 40.0, 0.5, 0.10, 0.20};
        double[] updated = {100.0, 100.0, 1.0, 0.05, 0.20};

        try (OffHeapMemoryManager manager = OffHeapMemoryManager.shared(1024)) {
            MemorySegment segment = manager.allocateDoubleArray(initial);
            assertThat(manager.readAll(segment)).containsExactly(initial);
            assertThat(manager.getAllocatedBytes()).isEqualTo(40L);

            // Reuse existing segment without allocating new native memory
            manager.writeAll(segment, updated);
            assertThat(manager.readAll(segment)).containsExactly(updated);
            assertThat(manager.getAllocatedBytes()).isEqualTo(40L);
        }
    }

    @Test
    void allocatesSingleDouble() {
        try (OffHeapMemoryManager manager = OffHeapMemoryManager.confined(64)) {
            MemorySegment segment = manager.allocateSingleDouble(10.4506);
            assertThat(manager.readDouble(segment, 0)).isEqualTo(10.4506);
            assertThat(manager.getAllocatedBytes()).isEqualTo(8L);
        }
    }

    @Test
    void buildsValidSequenceLayout() {
        SequenceLayout layout = OffHeapMemoryManager.doubleArrayLayout(5);
        assertThat(layout.elementCount()).isEqualTo(5L);
        assertThat(layout.byteSize()).isEqualTo(40L);
    }

    @Test
    void preventsAccessAfterCloseAndCloseIsIdempotent() {
        OffHeapMemoryManager manager = OffHeapMemoryManager.confined(128);
        MemorySegment segment = manager.allocateDoubleArray(new double[]{1.0, 2.0});

        manager.close();
        assertThat(manager.isOpen()).isFalse();
        assertThat(manager.getAllocatedBytes()).isZero();

        // Calling close() again is safe
        manager.close();

        assertThatThrownBy(() -> manager.readDouble(segment, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> manager.writeDouble(segment, 0, 9.0))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> manager.allocateDoubles(1))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void enforcesMaxByteBudget() {
        try (OffHeapMemoryManager manager = OffHeapMemoryManager.confined(16)) {
            manager.allocateDoubles(2); // 16 bytes -> allowed

            assertThatThrownBy(() -> manager.allocateDoubles(1))
                    .isInstanceOf(MemoryLimitExceededException.class)
                    .hasMessageContaining("exceed cap");
        }
    }

    @Test
    void rejectsInvalidArgumentsAndOutOfBoundsAccess() {
        assertThatThrownBy(() -> OffHeapMemoryManager.confined(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> OffHeapMemoryManager.doubleArrayLayout(0))
                .isInstanceOf(IllegalArgumentException.class);

        try (OffHeapMemoryManager manager = OffHeapMemoryManager.confined(128)) {
            assertThatThrownBy(() -> manager.allocateDoubles(-1))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> manager.allocateDoubleArray(new double[0]))
                    .isInstanceOf(IllegalArgumentException.class);

            MemorySegment segment = manager.allocateDoubles(2);
            assertThatThrownBy(() -> manager.readDouble(segment, 2))
                    .isInstanceOf(IndexOutOfBoundsException.class);
            assertThatThrownBy(() -> manager.writeDouble(segment, -1, 5.0))
                    .isInstanceOf(IndexOutOfBoundsException.class);
            assertThatThrownBy(() -> manager.writeAll(segment, new double[]{1.0, 2.0, 3.0}))
                    .isInstanceOf(IndexOutOfBoundsException.class);
        }
    }
}
