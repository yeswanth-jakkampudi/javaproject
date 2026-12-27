package com.panamamatrix.persistence;

import com.panamamatrix.entity.FinancialInstrument;
import com.panamamatrix.entity.PricingRequest;
import com.panamamatrix.entity.PricingRequestStatus;
import com.panamamatrix.entity.PricingResult;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;
import com.panamamatrix.repository.FinancialInstrumentRepository;
import com.panamamatrix.repository.PricingRequestRepository;
import com.panamamatrix.repository.PricingResultJpaRepository;
import com.panamamatrix.service.PricingPersistenceService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Integration test verifying Flyway migrations, Hibernate schema validation,
 * entity relationships, timestamps, and CRUD persistence against a local PostgreSQL instance.
 *
 * <p>Requires {@code DB_PASSWORD} (and optionally {@code DB_URL} / {@code DB_USERNAME})
 * to be set in the environment with PostgreSQL running locally.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".+")
class PricingPersistenceIT {

    @Autowired
    private PricingPersistenceService persistenceService;

    @Autowired
    private FinancialInstrumentRepository instrumentRepository;

    @Autowired
    private PricingRequestRepository requestRepository;

    @Autowired
    private PricingResultJpaRepository resultRepository;

    @Test
    void persistsAndCascadesInstrumentRequestAndResult() {
        FinancialInstrument instrument = persistenceService.createInstrument(
                "AAPL", OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0);
        assertThat(instrument.getId()).isNotNull();
        assertThat(instrument.getCreatedAt()).isNotNull();
        assertThat(instrument.getUpdatedAt()).isNotNull();

        PricingResult result = persistenceService.executeAndPersistPricing(instrument.getId(), EngineType.HEAP);
        assertThat(result.getId()).isNotNull();
        assertThat(result.getCalculatedAt()).isNotNull();
        assertThat(result.getComputedPrice()).isCloseTo(10.4506, within(1e-3));

        PricingRequest request = persistenceService.getPricingRequest(result.getPricingRequest().getId());
        assertThat(request.getStatus()).isEqualTo(PricingRequestStatus.COMPLETED);
        assertThat(request.getRequestedAt()).isNotNull();

        assertThat(resultRepository.findByPricingRequestId(request.getId())).isPresent();

        // Deleting parent instrument cascades to requests and results
        persistenceService.deleteInstrument(instrument.getId());
        assertThat(instrumentRepository.findById(instrument.getId())).isEmpty();
        assertThat(requestRepository.findById(request.getId())).isEmpty();
        assertThat(resultRepository.findById(result.getId())).isEmpty();
    }
}
