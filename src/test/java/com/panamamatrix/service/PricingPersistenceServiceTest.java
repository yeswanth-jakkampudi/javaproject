package com.panamamatrix.service;

import com.panamamatrix.entity.FinancialInstrument;
import com.panamamatrix.entity.PricingRequest;
import com.panamamatrix.entity.PricingRequestStatus;
import com.panamamatrix.entity.PricingResult;
import com.panamamatrix.exception.InvalidOptionException;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.HeapBlackScholesEngine;
import com.panamamatrix.pricing.OptionType;
import com.panamamatrix.pricing.PricingEngineFactory;
import com.panamamatrix.repository.FinancialInstrumentRepository;
import com.panamamatrix.repository.PricingRequestRepository;
import com.panamamatrix.repository.PricingResultJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingPersistenceServiceTest {

    @Mock
    private FinancialInstrumentRepository instrumentRepository;

    @Mock
    private PricingRequestRepository requestRepository;

    @Mock
    private PricingResultJpaRepository resultRepository;

    private PricingPersistenceService service;

    @BeforeEach
    void setUp() {
        PricingEngineFactory factory = new PricingEngineFactory(List.of(new HeapBlackScholesEngine()));
        service = new PricingPersistenceService(instrumentRepository, requestRepository, resultRepository, factory);
    }

    @Test
    void createsUpdatesAndDeletesFinancialInstrument() {
        UUID id = UUID.randomUUID();
        when(instrumentRepository.save(any(FinancialInstrument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FinancialInstrument created = service.createInstrument(
                "aapl", OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0);

        assertThat(created.getSymbol()).isEqualTo("AAPL");
        assertThat(created.getOptionType()).isEqualTo(OptionType.CALL);

        when(instrumentRepository.findById(id)).thenReturn(Optional.of(created));
        FinancialInstrument updated = service.updateInstrument(
                id, "msft", OptionType.PUT, 42.0, 40.0, 0.5, 0.10, 0.20, 0.0);

        assertThat(updated.getSymbol()).isEqualTo("MSFT");
        assertThat(updated.getOptionType()).isEqualTo(OptionType.PUT);
        assertThat(updated.getSpotPrice()).isEqualTo(42.0);

        service.deleteInstrument(id);
        verify(instrumentRepository).delete(created);
    }

    @Test
    void executesPricingAndPersistsRequestAndResultRelationship() {
        UUID instrumentId = UUID.randomUUID();
        FinancialInstrument instrument = new FinancialInstrument(
                "AAPL", OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0);

        when(instrumentRepository.findById(instrumentId)).thenReturn(Optional.of(instrument));
        when(requestRepository.save(any(PricingRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(resultRepository.save(any(PricingResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PricingResult result = service.executeAndPersistPricing(instrumentId, EngineType.HEAP);

        assertThat(result.getComputedPrice()).isCloseTo(10.4506, within(1e-3));
        assertThat(result.getD1()).isCloseTo(0.35, within(1e-12));
        assertThat(result.getD2()).isCloseTo(0.15, within(1e-12));
        assertThat(result.isExpired()).isFalse();
        assertThat(result.getPricingRequest().getInstrument()).isSameAs(instrument);
        assertThat(result.getPricingRequest().getStatus()).isEqualTo(PricingRequestStatus.COMPLETED);
    }

    @Test
    void rejectsInvalidInstrumentInputsBeforeSaving() {
        assertThatThrownBy(() -> service.createInstrument(
                "AAPL", OptionType.CALL, -10.0, 100.0, 1.0, 0.05, 0.20, 0.0))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("spotPrice");

        assertThatThrownBy(() -> service.createInstrument(
                "   ", OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("symbol");

        assertThatThrownBy(() -> service.createInstrument(
                null, OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("symbol");
    }

    @Test
    void throwsResourceNotFoundForMissingEntities() {
        UUID missingId = UUID.randomUUID();
        when(instrumentRepository.findById(missingId)).thenReturn(Optional.empty());
        when(requestRepository.findById(missingId)).thenReturn(Optional.empty());
        when(resultRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getInstrument(missingId))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.getPricingRequest(missingId))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.getPricingResult(missingId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
