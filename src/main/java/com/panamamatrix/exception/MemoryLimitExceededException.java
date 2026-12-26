package com.panamamatrix.exception;

/**
 * Thrown when a requested off-heap allocation exceeds the configured safety cap.
 */
public class MemoryLimitExceededException extends RuntimeException {
    public MemoryLimitExceededException(String message) {
        super(message);
    }
}
