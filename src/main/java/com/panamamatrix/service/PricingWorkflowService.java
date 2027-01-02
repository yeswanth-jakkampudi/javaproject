package com.panamamatrix.service;

import com.panamamatrix.dto.PricingWorkflowRequest;
import com.panamamatrix.dto.PricingWorkflowResponse;
import com.panamamatrix.entity.FinancialInstrument;
import com.panamamatrix.entity.PricingRequest;
import com.panamamatrix.entity.PricingRequestStatus;
import com.panamamatrix.entity.PricingResult;
import com.panamamatrix.exception.InvalidOptionException;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionContract;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Orchestrates the end-to-end transactional pricing workflow backed by PostgreSQL:
 *
 * <ol>
 *   <li>Validate input contract parameters.</li>
 *   <li>Resolve or create the parent {@link FinancialInstrument}.</li>
 *   <li>Persist {@link PricingRequest} with status {@code PENDING}.</li>
 *   <li>Execute the resolved {@link PricingEngine} calculation.</li>
 *   <li>Validate the computed result (finite and non-negative) before persisting.</li>
 *   <li>Persist {@link PricingResult} linked 1-to-1 to {@link PricingRequest} and mark {@code COMPLETED}.</li>
 *   <li>Return {@link PricingWorkflowResponse}.</li>
 * </ol>
 *
 * <p>Because the workflow runs in a single {@link Transactional} boundary, any
 * validation error, engine unavailability, or invalid calculation result rolls
 * back cleanly so no invalid or orphaned rows are ever persisted.
 */
@Service
public class PricingWorkflowService {

    private static final Logger log = LoggerFactory.getLogger(PricingWorkflowService.class);

    private final FinancialInstrumentRepository instrumentRepository;
    private final PricingRequestRepository requestRepository;
    private final PricingResultJpaRepository resultRepository;
    private final PricingEngineFactory engineFactory;

    public PricingWorkflowService(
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

    @Transactional
    public PricingWorkflowResponse executeWorkflow(PricingWorkflowRequest req) {
        // 1. Validate engine availability and inputs BEFORE any writes.
        EngineType engineType = req.resolvedEngineType();
        PricingEngine engine = engineFactory.resolve(engineType);

        // 2. Resolve existing instrument or create a new one from validated direct inputs.
        FinancialInstrument instrument = resolveOrCreateInstrument(req);

        // 3. Persist the PricingRequest (PENDING).
        PricingRequest pricingRequest = requestRepository.save(new PricingRequest(
                instrument,
                engineType,
                instrument.getOptionType(),
                instrument.getSpotPrice(),
                instrument.getStrikePrice(),
                instrument.getTimeToMaturityYears(),
                instrument.getRiskFreeRate(),
                instrument.getVolatility(),
                instrument.getDividendYield()
        ));

        OptionContract contract = new OptionContract(
                pricingRequest.getOptionType(),
                pricingRequest.getSpotPrice(),
                pricingRequest.getStrikePrice(),
                pricingRequest.getTimeToMaturityYears(),
                pricingRequest.getRiskFreeRate(),
                pricingRequest.getVolatility(),
                pricingRequest.getDividendYield()
        );

        // 4. Calculate option price via the quantitative pricing engine.
        long startNs = System.nanoTime();
        PricingOutput output = engine.priceSingle(contract);
        long elapsedNs = System.nanoTime() - startNs;

        // 5. Guard against invalid / non-finite / negative outputs before persisting.
        if (output == null || !Double.isFinite(output.price()) || output.price() < 0.0) {
            log.error("Invalid pricing result for requestId={}: {}", pricingRequest.getId(), output);
            throw new IllegalStateException("Pricing engine produced an invalid result and transaction was rolled back.");
        }

        // 6. Save PricingResult associated with PricingRequest and mark COMPLETED.
        PricingResult savedResult = resultRepository.save(new PricingResult(
                pricingRequest,
                output.price(),
                Double.isFinite(output.d1()) ? output.d1() : null,
                Double.isFinite(output.d2()) ? output.d2() : null,
                output.expired(),
                elapsedNs
        ));
        pricingRequest.markCompleted(savedResult);
        requestRepository.save(pricingRequest);

        log.info("Workflow completed: requestId={} resultId={} instrumentId={} price={} durationNs={}",
                pricingRequest.getId(), savedResult.getId(), instrument.getId(), output.price(), elapsedNs);

        // 7. Return unified workflow response.
        return PricingWorkflowResponse.from(pricingRequest, savedResult);
    }

    @Transactional(readOnly = true)
    public Page<PricingWorkflowResponse> getHistory(
            UUID instrumentId,
            PricingRequestStatus status,
            Pageable pageable
    ) {
        Page<PricingRequest> requests;
        if (instrumentId != null && status != null) {
            requests = requestRepository.findByInstrumentIdAndStatus(instrumentId, status, pageable);
        } else if (instrumentId != null) {
            requests = requestRepository.findByInstrumentId(instrumentId, pageable);
        } else if (status != null) {
            requests = requestRepository.findByStatus(status, pageable);
        } else {
            requests = requestRepository.findAll(pageable);
        }

        List<UUID> requestIds = requests.getContent().stream()
                .map(PricingRequest::getId)
                .filter(java.util.Objects::nonNull)
                .toList();

        Map<UUID, PricingResult> resultsByRequestId = requestIds.isEmpty()
                ? Map.of()
                : resultRepository.findByPricingRequestIdIn(requestIds).stream()
                        .collect(Collectors.toMap(
                                result -> result.getPricingRequest().getId(),
                                Function.identity(),
                                (existing, duplicate) -> existing
                        ));

        return requests.map(request ->
                PricingWorkflowResponse.from(request, resultsByRequestId.get(request.getId())));
    }

    @Transactional(readOnly = true)
    public PricingWorkflowResponse getHistoryByRequestId(UUID requestId) {
        PricingRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("PricingRequest not found: " + requestId));
        PricingResult result = resultRepository.findByPricingRequestId(requestId).orElse(null);
        return PricingWorkflowResponse.from(request, result);
    }

    private FinancialInstrument resolveOrCreateInstrument(PricingWorkflowRequest req) {
        if (req.instrumentId() != null) {
            return instrumentRepository.findById(req.instrumentId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "FinancialInstrument not found: " + req.instrumentId()));
        }

        validateDirectFieldsPresent(req);
        double dividendYield = req.resolvedDividendYield();
        PricingInputValidator.validate(
                req.optionType(),
                req.spotPrice(),
                req.strikePrice(),
                req.timeToMaturityYears(),
                req.riskFreeRate(),
                req.volatility(),
                dividendYield
        );

        String normalizedSymbol = (req.symbol() != null && !req.symbol().isBlank())
                ? req.symbol().trim().toUpperCase()
                : "OPTION";

        return instrumentRepository.save(new FinancialInstrument(
                normalizedSymbol,
                req.optionType(),
                req.spotPrice(),
                req.strikePrice(),
                req.timeToMaturityYears(),
                req.riskFreeRate(),
                req.volatility(),
                dividendYield
        ));
    }

    private void validateDirectFieldsPresent(PricingWorkflowRequest req) {
        if (req.optionType() == null) {
            throw new InvalidOptionException("optionType is required when instrumentId is not provided");
        }
        if (req.spotPrice() == null) {
            throw new InvalidOptionException("spotPrice is required when instrumentId is not provided");
        }
        if (req.strikePrice() == null) {
            throw new InvalidOptionException("strikePrice is required when instrumentId is not provided");
        }
        if (req.timeToMaturityYears() == null) {
            throw new InvalidOptionException("timeToMaturityYears is required when instrumentId is not provided");
        }
        if (req.riskFreeRate() == null) {
            throw new InvalidOptionException("riskFreeRate is required when instrumentId is not provided");
        }
        if (req.volatility() == null) {
            throw new InvalidOptionException("volatility is required when instrumentId is not provided");
        }
    }
}
