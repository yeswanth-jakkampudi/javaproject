package com.panamamatrix.exception;

import com.panamamatrix.pricing.EngineType;

/**
 * Thrown when a requested pricing engine backend is not yet registered or enabled.
 */
public class EngineUnavailableException extends RuntimeException {
    private final EngineType engineType;

    public EngineUnavailableException(EngineType engineType, String message) {
        super(message);
        this.engineType = engineType;
    }

    public EngineType getEngineType() {
        return engineType;
    }
}
