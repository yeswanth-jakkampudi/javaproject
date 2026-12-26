package com.panamamatrix.pricing;

import com.panamamatrix.exception.EngineUnavailableException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Resolves {@link EngineType} requests to registered {@link PricingEngine} Spring beans.
 */
@Component
public class PricingEngineFactory {

    private final Map<EngineType, PricingEngine> engines = new EnumMap<>(EngineType.class);

    public PricingEngineFactory(List<PricingEngine> availableEngines) {
        for (PricingEngine engine : availableEngines) {
            engines.put(engine.engineType(), engine);
        }
    }

    public PricingEngine resolve(EngineType engineType) {
        PricingEngine engine = engines.get(engineType);
        if (engine == null) {
            throw new EngineUnavailableException(engineType, unavailableMessage(engineType));
        }
        return engine;
    }

    public List<EngineDescriptor> listAllEngines() {
        return List.of(
                describeOrPlaceholder(
                        EngineType.HEAP,
                        "Pure Java JVM-heap Black-Scholes-Merton reference baseline"
                ),
                describeOrPlaceholder(
                        EngineType.OFF_HEAP,
                        "Java 21 FFM API off-heap Structure-of-Arrays (SoA) engine"
                ),
                describeOrPlaceholder(
                        EngineType.NATIVE_C,
                        "Optional native C kernel invoked via FFM Linker downcall"
                )
        );
    }

    private EngineDescriptor describeOrPlaceholder(EngineType type, String defaultDescription) {
        PricingEngine registered = engines.get(type);
        if (registered != null) {
            return registered.describe();
        }
        return new EngineDescriptor(type, false, defaultDescription, unavailableMessage(type));
    }

    private String unavailableMessage(EngineType type) {
        return switch (type) {
            case HEAP -> "Heap pricing engine is not registered.";
            case OFF_HEAP -> "Off-heap FFM engine is planned for the next implementation phase (Week 2).";
            case NATIVE_C -> "Optional native C kernel is not enabled/built in this environment.";
        };
    }
}
