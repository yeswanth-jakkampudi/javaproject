package com.panamamatrix.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized configuration bound from the {@code panama.*} YAML prefix.
 */
@ConfigurationProperties(prefix = "panama")
public record PanamaProperties(
        int maxBatchSize,
        int parallelThreshold,
        long maxOffHeapBytes,
        boolean nativeEnabled,
        String nativeLibraryPath
) {
}
