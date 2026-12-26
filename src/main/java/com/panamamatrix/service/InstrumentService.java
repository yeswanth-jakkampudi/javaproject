package com.panamamatrix.service;

import com.panamamatrix.dto.InstrumentRequest;
import com.panamamatrix.dto.InstrumentResponse;
import com.panamamatrix.entity.InstrumentEntity;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.PricingInputValidator;
import com.panamamatrix.repository.InstrumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Application-layer service managing CRUD operations for European option instruments.
 */
@Service
public class InstrumentService {

    private static final Logger log = LoggerFactory.getLogger(InstrumentService.class);

    private final InstrumentRepository instrumentRepository;

    public InstrumentService(InstrumentRepository instrumentRepository) {
        this.instrumentRepository = instrumentRepository;
    }

    @Transactional
    public InstrumentResponse create(InstrumentRequest request) {
        double dividendYield = request.resolvedDividendYield();
        PricingInputValidator.validate(
                request.optionType(),
                request.spotPrice(),
                request.strikePrice(),
                request.timeToMaturityYears(),
                request.riskFreeRate(),
                request.volatility(),
                dividendYield
        );

        InstrumentEntity entity = new InstrumentEntity(
                request.normalizedSymbol(),
                request.optionType(),
                request.spotPrice(),
                request.strikePrice(),
                request.timeToMaturityYears(),
                request.riskFreeRate(),
                request.volatility(),
                dividendYield
        );

        InstrumentEntity saved = instrumentRepository.save(entity);
        log.info("Created instrument id={} symbol={} type={}",
                saved.getId(), saved.getSymbol(), saved.getOptionType());
        return InstrumentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<InstrumentResponse> list(String symbol, Pageable pageable) {
        Page<InstrumentEntity> page = (symbol != null && !symbol.isBlank())
                ? instrumentRepository.findBySymbolIgnoreCase(symbol.trim(), pageable)
                : instrumentRepository.findAll(pageable);
        log.debug("Listed instruments page={} size={} total={}",
                page.getNumber(), page.getSize(), page.getTotalElements());
        return page.map(InstrumentResponse::from);
    }

    @Transactional(readOnly = true)
    public InstrumentResponse getById(UUID id) {
        InstrumentEntity entity = findEntityOrThrow(id);
        return InstrumentResponse.from(entity);
    }

    @Transactional
    public InstrumentResponse update(UUID id, InstrumentRequest request) {
        InstrumentEntity entity = findEntityOrThrow(id);
        double dividendYield = request.resolvedDividendYield();
        PricingInputValidator.validate(
                request.optionType(),
                request.spotPrice(),
                request.strikePrice(),
                request.timeToMaturityYears(),
                request.riskFreeRate(),
                request.volatility(),
                dividendYield
        );

        entity.update(
                request.normalizedSymbol(),
                request.optionType(),
                request.spotPrice(),
                request.strikePrice(),
                request.timeToMaturityYears(),
                request.riskFreeRate(),
                request.volatility(),
                dividendYield
        );

        InstrumentEntity saved = instrumentRepository.save(entity);
        log.info("Updated instrument id={} symbol={} type={}",
                saved.getId(), saved.getSymbol(), saved.getOptionType());
        return InstrumentResponse.from(saved);
    }

    @Transactional
    public void delete(UUID id) {
        InstrumentEntity entity = findEntityOrThrow(id);
        instrumentRepository.delete(entity);
        log.info("Deleted instrument id={} symbol={}", id, entity.getSymbol());
    }

    @Transactional(readOnly = true)
    public InstrumentEntity findEntityOrThrow(UUID id) {
        return instrumentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Instrument not found: " + id));
    }
}
