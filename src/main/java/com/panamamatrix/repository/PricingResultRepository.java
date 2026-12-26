package com.panamamatrix.repository;

import com.panamamatrix.entity.PricingResultEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA repository for {@link PricingResultEntity}.
 */
public interface PricingResultRepository extends JpaRepository<PricingResultEntity, UUID> {

    Page<PricingResultEntity> findByBatchId(UUID batchId, Pageable pageable);
}
