package com.panamamatrix.service;

import com.panamamatrix.entity.FinancialInstrument;
import com.panamamatrix.entity.PricingRequest;
import com.panamamatrix.entity.PricingResult;
import com.panamamatrix.exception.InvalidOptionException;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionContract;
import com.panamamatrix.pricing.OptionType;
import com.panamamatrix.pricing.PricingEngine;
import com.panamamatrix.pricing.PricingEngineFactory;
import com.panamamatrix.pricing.PricingInputValidator;
import com.panamamatrix.pricing.PricingOutput;
import com.panamamatrix.repository.FinancialInstrumentRepository;
import com.panamamatrix.repository.PricingRequestRepository;
import com.panamamatrix.repository.PricingResultJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Transactional persistence service managing CRUD operations for
 * {@link FinancialInstrument}, {@link PricingRequest}, and {@link PricingResult}.
 */
@Service
public class PricingPersistenceService {

    private static final Logger log = LoggerFactory.getLogger(PricingPersistenceService.class);

    private final FinancialInstrumentRepository instrumentRepository;
    private final PricingRequestRepository requestRepository;
    private final PricingResultJpaRepository resultRepository;
    private final PricingEngineFactory engineFactory;

    public PricingPersistenceService(
            FinancialInstrumentRepository instrumentRepository,
            PricingRequestRepository requestRepository,
            PricingResultJpaRepository resultRepository,
            PricingEngineFactory engineFactory
    ) {
        this.instrumentRepository = instrumentRepository;
        this.requestRepository = requestRepository;
        this.resultRepository = resultRepository;
        this.engineFactory = engineFactory;
    }

    // --- FinancialInstrument CRUD ---

    @Transactional
    public FinancialInstrument createInstrument(
            String symbol,
            OptionType optionType,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility,
            double dividendYield
    ) {
        String normalizedSymbol = normalizeSymbol(symbol);
        PricingInputValidator.validate(
                optionType, spotPrice, strikePrice, timeToMaturityYears, riskFreeRate, volatility, dividendYield);
        FinancialInstrument saved = instrumentRepository.save(new FinancialInstrument(
                normalizedSymbol,
                optionType,
                spotPrice,
                strikePrice,
                timeToMaturityYears,
                riskFreeRate,
                volatility,
                dividendYield
        ));
        log.info("Persisted FinancialInstrument id={} symbol={}", saved.getId(), saved.getSymbol());
        return saved;
    }

    @Transactional(readOnly = true)
    public FinancialInstrument getInstrument(UUID id) {
        return instrumentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FinancialInstrument not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<FinancialInstrument> listInstruments(String symbol, Pageable pageable) {
        return (symbol != null && !symbol.isBlank())
                ? instrumentRepository.findBySymbolIgnoreCase(symbol.trim(), pageable)
                : instrumentRepository.findAll(pageable);
    }

    @Transactional
    public FinancialInstrument updateInstrument(
            UUID id,
            String symbol,
            OptionType optionType,
            double spotPrice,
            double strikePrice,
            double timeToMaturityYears,
            double riskFreeRate,
            double volatility,
            double dividendYield
    ) {
        FinancialInstrument instrument = getInstrument(id);
        String normalizedSymbol = normalizeSymbol(symbol);
        PricingInputValidator.validate(
                optionType, spotPrice, strikePrice, timeToMaturityYears, riskFreeRate, volatility, dividendYield);
        instrument.updateParameters(
                normalizedSymbol,
                optionType,
                spotPrice,
                strikePrice,
                timeToMaturityYears,
                riskFreeRate,
                volatility,
                dividendYield
        );
        FinancialInstrument saved = instrumentRepository.save(instrument);
        log.info("Updated FinancialInstrument id={} symbol={}", saved.getId(), saved.getSymbol());
        return saved;
    }

    @Transactional
    public void deleteInstrument(UUID id) {
        FinancialInstrument instrument = getInstrument(id);
        instrumentRepository.delete(instrument);
        log.info("Deleted FinancialInstrument id={}", id);
    }

    // --- PricingRequest & PricingResult CRUD ---

    @Transactional
    public PricingResult executeAndPersistPricing(UUID instrumentId, EngineType engineType) {
        FinancialInstrument instrument = getInstrument(instrumentId);
        EngineType resolvedEngine = engineType != null ? engineType : EngineType.HEAP;

        PricingRequest request = requestRepository.save(new PricingRequest(
                instrument,
                resolvedEngine,
                instrument.getOptionType(),
                instrument.getSpotPrice(),
                instrument.getStrikePrice(),
                instrument.getTimeToMaturityYears(),
                instrument.getRiskFreeRate(),
                instrument.getVolatility(),
                instrument.getDividendYield()
        ));

        PricingEngine engine = engineFactory.resolve(resolvedEngine);
        OptionContract contract = new OptionContract(
                request.getOptionType(),
                request.getSpotPrice(),
                request.getStrikePrice(),
                request.getTimeToMaturityYears(),
                request.getRiskFreeRate(),
                request.getVolatility(),
                request.getDividendYield()
        );

        long startNs = System.nanoTime();
        PricingOutput output = engine.priceSingle(contract);
        long elapsedNs = System.nanoTime() - startNs;

        if (output == null || !Double.isFinite(output.price()) || output.price() < 0.0) {
            log.error("Invalid pricing result for requestId={}: {}", request.getId(), output);
            throw new IllegalStateException("Pricing engine produced an invalid result and transaction was rolled back.");
        }

        PricingResult result = new PricingResult(
                request,
                output.price(),
                Double.isFinite(output.d1()) ? output.d1() : null,
                Double.isFinite(output.d2()) ? output.d2() : null,
                output.expired(),
                elapsedNs
        );
        PricingResult savedResult = resultRepository.save(result);
        request.markCompleted(savedResult);
        requestRepository.save(request);

        log.info("Persisted PricingRequest id={} and PricingResult id={} price={}",
                request.getId(), savedResult.getId(), savedResult.getComputedPrice());
        return savedResult;
    }

    @Transactional(readOnly = true)
    public PricingRequest getPricingRequest(UUID id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PricingRequest not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<PricingRequest> listPricingRequests(UUID instrumentId, Pageable pageable) {
        return (instrumentId != null)
                ? requestRepository.findByInstrumentId(instrumentId, pageable)
                : requestRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public PricingResult getPricingResult(UUID id) {
        return resultRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PricingResult not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<PricingResult> listPricingResults(UUID instrumentId, Pageable pageable) {
        return (instrumentId != null)
                ? resultRepository.findByPricingRequestInstrumentId(instrumentId, pageable)
                : resultRepository.findAll(pageable);
    }

    @Transactional
    public void deletePricingRequest(UUID id) {
        PricingRequest request = getPricingRequest(id);
        requestRepository.delete(request);
        log.info("Deleted PricingRequest id={}", id);
    }

    private String normalizeSymbol(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            throw new InvalidOptionException("symbol must not be null or blank");
        }
        return symbol.trim().toUpperCase();
    }
}
