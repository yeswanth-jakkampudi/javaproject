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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Integration test verifying Flyway migrations, Hibernate schema validation,
 * entity relationships, timestamps, and CRUD persistence against real PostgreSQL.
 */
@SpringBootTest(properties = "spring.datasource.password=test")
@Testcontainers(disabledWithoutDocker = true)
class PricingPersistenceIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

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
