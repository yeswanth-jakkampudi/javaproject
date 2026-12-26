package com.panamamatrix.repository;

import com.panamamatrix.entity.PricingBatchEntity;
import com.panamamatrix.pricing.EngineType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA repository for {@link PricingBatchEntity}.
 */
public interface PricingBatchRepository extends JpaRepository<PricingBatchEntity, UUID> {

    Page<PricingBatchEntity> findByEngineType(EngineType engineType, Pageable pageable);
}
