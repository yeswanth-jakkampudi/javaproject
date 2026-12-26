package com.panamamatrix.service;

import com.panamamatrix.dto.BatchSummaryResponse;
import com.panamamatrix.entity.PricingBatchEntity;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.repository.PricingBatchRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Read-only query service for persisted pricing batch runs.
 */
@Service
@Transactional(readOnly = true)
public class BatchService {

    private final PricingBatchRepository batchRepository;

    public BatchService(PricingBatchRepository batchRepository) {
        this.batchRepository = batchRepository;
    }

    public Page<BatchSummaryResponse> listBatches(EngineType engineType, Pageable pageable) {
        Page<PricingBatchEntity> page = (engineType != null)
                ? batchRepository.findByEngineType(engineType, pageable)
                : batchRepository.findAll(pageable);
        return page.map(BatchSummaryResponse::from);
    }

    public BatchSummaryResponse getBatch(UUID batchId) {
        PricingBatchEntity entity = batchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Pricing batch not found: " + batchId));
        return BatchSummaryResponse.from(entity);
    }
}
