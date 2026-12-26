package com.panamamatrix.repository;

import com.panamamatrix.entity.PricingResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link PricingResult}.
 */
public interface PricingResultJpaRepository extends JpaRepository<PricingResult, UUID> {

    Optional<PricingResult> findByPricingRequestId(UUID pricingRequestId);

    Page<PricingResult> findByPricingRequestInstrumentId(UUID instrumentId, Pageable pageable);
}
