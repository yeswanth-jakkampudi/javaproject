package com.panamamatrix.exception;

/**
 * Thrown when an option contract contains invalid financial or mathematical inputs.
 */
public class InvalidOptionException extends RuntimeException {
    public InvalidOptionException(String message) {
        super(message);
    }
}
