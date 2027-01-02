package com.panamamatrix.repository;

import com.panamamatrix.entity.PricingRequest;
import com.panamamatrix.entity.PricingRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA repository for {@link PricingRequest}.
 */
public interface PricingRequestRepository extends JpaRepository<PricingRequest, UUID> {

    Page<PricingRequest> findByInstrumentId(UUID instrumentId, Pageable pageable);

    Page<PricingRequest> findByStatus(PricingRequestStatus status, Pageable pageable);

    Page<PricingRequest> findByInstrumentIdAndStatus(
            UUID instrumentId,
            PricingRequestStatus status,
            Pageable pageable
    );
}
