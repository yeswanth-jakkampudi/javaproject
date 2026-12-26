package com.panamamatrix.repository;

import com.panamamatrix.entity.PricingCalculationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA repository for {@link PricingCalculationEntity}.
 */
public interface PricingCalculationRepository extends JpaRepository<PricingCalculationEntity, UUID> {

    Page<PricingCalculationEntity> findByInstrumentId(UUID instrumentId, Pageable pageable);
}
