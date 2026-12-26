package com.panamamatrix.service;

import com.panamamatrix.dto.PricingCalculateRequest;
import com.panamamatrix.dto.PricingCalculationResponse;
import com.panamamatrix.entity.InstrumentEntity;
import com.panamamatrix.entity.PricingCalculationEntity;
import com.panamamatrix.exception.InvalidOptionException;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionContract;
import com.panamamatrix.pricing.PricingEngine;
import com.panamamatrix.pricing.PricingEngineFactory;
import com.panamamatrix.pricing.PricingOutput;
import com.panamamatrix.repository.PricingCalculationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Application-layer service that executes Black-Scholes pricing calculations,
 * persists results to PostgreSQL, and serves historical pricing queries.
 */
@Service
public class PricingCalculationService {

    private static final Logger log = LoggerFactory.getLogger(PricingCalculationService.class);

    private final PricingEngineFactory engineFactory;
    private final InstrumentService instrumentService;
    private final PricingCalculationRepository calculationRepository;

    public PricingCalculationService(
            PricingEngineFactory engineFactory,
            InstrumentService instrumentService,
            PricingCalculationRepository calculationRepository
    ) {
        this.engineFactory = engineFactory;
        this.instrumentService = instrumentService;
        this.calculationRepository = calculationRepository;
    }

    @Transactional
    public PricingCalculationResponse calculateAndSave(PricingCalculateRequest request) {
        EngineType engineType = request.resolvedEngineType();
        UUID instrumentId = request.instrumentId();
        String symbol;
        OptionContract contract;

        if (instrumentId != null) {
            InstrumentEntity instrument = instrumentService.findEntityOrThrow(instrumentId);
            symbol = instrument.getSymbol();
            contract = new OptionContract(
                    instrument.getOptionType(),
                    instrument.getSpotPrice(),
                    instrument.getStrikePrice(),
                    instrument.getTimeToMaturityYears(),
                    instrument.getRiskFreeRate(),
                    instrument.getVolatility(),
                    instrument.getDividendYield()
            );
        } else {
            validateDirectInputsPresent(request);
            symbol = (request.symbol() != null && !request.symbol().isBlank())
                    ? request.symbol().trim().toUpperCase()
                    : null;
            contract = new OptionContract(
                    request.optionType(),
                    request.spotPrice(),
                    request.strikePrice(),
                    request.timeToMaturityYears(),
                    request.riskFreeRate(),
                    request.volatility(),
                    request.resolvedDividendYield()
            );
        }

        PricingEngine engine = engineFactory.resolve(engineType);

        long startNs = System.nanoTime();
        PricingOutput output = engine.priceSingle(contract);
        long elapsedNs = System.nanoTime() - startNs;

        PricingCalculationEntity entity = new PricingCalculationEntity(
                instrumentId,
                symbol,
                contract.optionType(),
                engineType,
                contract.spotPrice(),
                contract.strikePrice(),
                contract.timeToMaturityYears(),
                contract.riskFreeRate(),
                contract.volatility(),
                contract.dividendYield(),
                output.price(),
                Double.isFinite(output.d1()) ? output.d1() : null,
                Double.isFinite(output.d2()) ? output.d2() : null,
                output.expired(),
                elapsedNs
        );

        PricingCalculationEntity saved = calculationRepository.save(entity);
        log.info("Calculated and saved pricing result id={} instrumentId={} type={} engine={} price={} durationNs={}",
                saved.getId(), instrumentId, contract.optionType(), engineType, output.price(), elapsedNs);
        return PricingCalculationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<PricingCalculationResponse> listResults(UUID instrumentId, Pageable pageable) {
        Page<PricingCalculationEntity> page = (instrumentId != null)
                ? calculationRepository.findByInstrumentId(instrumentId, pageable)
                : calculationRepository.findAll(pageable);
        log.debug("Listed pricing results page={} size={} total={}",
                page.getNumber(), page.getSize(), page.getTotalElements());
        return page.map(PricingCalculationResponse::from);
    }

    @Transactional(readOnly = true)
    public PricingCalculationResponse getResultById(UUID id) {
        PricingCalculationEntity entity = calculationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pricing result not found: " + id));
        return PricingCalculationResponse.from(entity);
    }

    private void validateDirectInputsPresent(PricingCalculateRequest request) {
        if (request.optionType() == null) {
            throw new InvalidOptionException("optionType is required when instrumentId is not provided");
        }
        if (request.spotPrice() == null) {
            throw new InvalidOptionException("spotPrice is required when instrumentId is not provided");
        }
        if (request.strikePrice() == null) {
            throw new InvalidOptionException("strikePrice is required when instrumentId is not provided");
        }
        if (request.timeToMaturityYears() == null) {
            throw new InvalidOptionException("timeToMaturityYears is required when instrumentId is not provided");
        }
        if (request.riskFreeRate() == null) {
            throw new InvalidOptionException("riskFreeRate is required when instrumentId is not provided");
        }
        if (request.volatility() == null) {
            throw new InvalidOptionException("volatility is required when instrumentId is not provided");
        }
    }
}
