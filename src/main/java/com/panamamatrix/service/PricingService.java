package com.panamamatrix.service;

import com.panamamatrix.dto.EngineInfoResponse;
import com.panamamatrix.dto.SinglePriceRequest;
import com.panamamatrix.dto.SinglePriceResponse;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionContract;
import com.panamamatrix.pricing.PricingEngine;
import com.panamamatrix.pricing.PricingEngineFactory;
import com.panamamatrix.pricing.PricingOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application-layer service handling pricing orchestration, timing, and DTO mapping.
 *
 * <p>All business logic stays here so REST controllers remain thin HTTP adapters.
 */
@Service
public class PricingService {

    private static final Logger log = LoggerFactory.getLogger(PricingService.class);

    private final PricingEngineFactory engineFactory;

    public PricingService(PricingEngineFactory engineFactory) {
        this.engineFactory = engineFactory;
    }

    public SinglePriceResponse priceSingle(SinglePriceRequest request) {
        EngineType engineType = request.resolvedEngineType();
        OptionContract contract = request.toDomainContract();
        PricingEngine engine = engineFactory.resolve(engineType);

        long startNs = System.nanoTime();
        PricingOutput output = engine.priceSingle(contract);
        long elapsedNs = System.nanoTime() - startNs;

        log.debug("Priced single {} option using {} engine in {} ns -> price={}",
                contract.optionType(), engineType, elapsedNs, output.price());

        return new SinglePriceResponse(
                contract.optionType(),
                engineType,
                output.price(),
                Double.isFinite(output.d1()) ? output.d1() : null,
                Double.isFinite(output.d2()) ? output.d2() : null,
                output.expired(),
                elapsedNs
        );
    }

    public List<EngineInfoResponse> listEngines() {
        return engineFactory.listAllEngines().stream()
                .map(EngineInfoResponse::from)
                .toList();
    }
}
