package com.panamamatrix.memory;

import com.panamamatrix.config.PanamaProperties;
import com.panamamatrix.exception.MemoryLimitExceededException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OffHeapMemoryGuardTest {

    private final PanamaProperties properties =
            new PanamaProperties(1000, 100, 73L * 500, false, "");
    private final OffHeapMemoryGuard guard = new OffHeapMemoryGuard(properties);

    @Test
    void verifiesJava21FfmConfinedArenaWorks() {
        assertThat(guard.verifyFfmAvailable()).isTrue();
    }

    @Test
    void estimatesExactBytesPerContractForSoaLayout() {
        // 9 doubles (72 bytes) + 1 byte optionType = 73 bytes per contract
        assertThat(MemoryLayoutSpec.estimateBytesForBatch(100)).isEqualTo(7300L);
    }

    @Test
    void rejectsBatchExceedingByteCap() {
        assertThatThrownBy(() -> guard.validateBatchBudget(501))
                .isInstanceOf(MemoryLimitExceededException.class)
                .hasMessageContaining("exceeds cap");
    }

    @Test
    void acceptsBatchWithinLimits() {
        guard.validateBatchBudget(500);
    }
}
