package com.panamamatrix.pricing;

/**
 * Supported quantitative pricing engine backends.
 */
public enum EngineType {
    /** Baseline engine executing on standard JVM heap objects. */
    HEAP,
    /** Java 21 FFM API off-heap Structure-of-Arrays engine (Week 2). */
    OFF_HEAP,
    /** Optional native C kernel invoked via FFM Linker (Week 3+ stretch). */
    NATIVE_C
}
