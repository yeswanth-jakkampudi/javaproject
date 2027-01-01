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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests covering custom Spring Data JPA query methods on
 * {@link FinancialInstrumentRepository}, {@link PricingRequestRepository},
 * and {@link PricingResultJpaRepository}.
 *
 * <p>Requires {@code DB_PASSWORD} set against a running local PostgreSQL instance.
 * Runs inside {@link Transactional} so test records roll back automatically.
 */
@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".+")
class PricingRepositoryIT {

    @Autowired
    private FinancialInstrumentRepository instrumentRepository;

    @Autowired
    private PricingRequestRepository requestRepository;

    @Autowired
    private PricingResultJpaRepository resultRepository;

    @Test
    void queriesInstrumentsRequestsAndResultsUsingCustomRepositoryMethods() {
        FinancialInstrument instrument = instrumentRepository.save(new FinancialInstrument(
                "NVDA", OptionType.CALL, 120.0, 115.0, 0.5, 0.05, 0.35, 0.0));

        Page<FinancialInstrument> bySymbol = instrumentRepository
                .findBySymbolIgnoreCase("nvda", PageRequest.of(0, 10));
        assertThat(bySymbol.getContent()).extracting(FinancialInstrument::getId).contains(instrument.getId());

        PricingRequest request = requestRepository.save(new PricingRequest(
                instrument, EngineType.HEAP, OptionType.CALL, 120.0, 115.0, 0.5, 0.05, 0.35, 0.0));

        PricingResult result = resultRepository.save(new PricingResult(
                request, 16.5, 0.42, 0.17, false, 12000L));
        request.markCompleted(result);
        requestRepository.save(request);

        assertThat(requestRepository.findByInstrumentId(instrument.getId(), PageRequest.of(0, 10)).getContent())
                .extracting(PricingRequest::getId).contains(request.getId());
        assertThat(requestRepository.findByStatus(PricingRequestStatus.COMPLETED, PageRequest.of(0, 10)).getContent())
                .extracting(PricingRequest::getId).contains(request.getId());
        assertThat(resultRepository.findByPricingRequestId(request.getId())).isPresent();
        assertThat(resultRepository
                .findByPricingRequestInstrumentId(instrument.getId(), PageRequest.of(0, 10)).getContent())
                .extracting(PricingResult::getId).contains(result.getId());
    }
}
