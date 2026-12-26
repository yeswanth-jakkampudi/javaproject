package com.panamamatrix.exception;

/**
 * Thrown when a requested persisted resource (such as a pricing batch) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
