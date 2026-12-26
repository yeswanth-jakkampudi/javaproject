package com.panamamatrix.service;

import com.panamamatrix.dto.PricingWorkflowRequest;
import com.panamamatrix.dto.PricingWorkflowResponse;
import com.panamamatrix.entity.FinancialInstrument;
import com.panamamatrix.entity.PricingRequest;
import com.panamamatrix.entity.PricingRequestStatus;
import com.panamamatrix.entity.PricingResult;
import com.panamamatrix.exception.EngineUnavailableException;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingWorkflowServiceTest {

    @Mock
    private FinancialInstrumentRepository instrumentRepository;

    @Mock
    private PricingRequestRepository requestRepository;

    @Mock
    private PricingResultJpaRepository resultRepository;

    private PricingWorkflowService workflowService;

    @BeforeEach
    void setUp() {
        PricingEngineFactory factory = new PricingEngineFactory(List.of(new HeapBlackScholesEngine()));
        workflowService = new PricingWorkflowService(
                instrumentRepository, requestRepository, resultRepository, factory);
    }

    @Test
    void executesFullWorkflowAndAssociatesResultWithRequest() {
        when(instrumentRepository.save(any(FinancialInstrument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(requestRepository.save(any(PricingRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(resultRepository.save(any(PricingResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PricingWorkflowRequest req = new PricingWorkflowRequest(
                null, "aapl", EngineType.HEAP, OptionType.CALL,
                100.0, 100.0, 1.0, 0.05, 0.20, 0.0
        );

        PricingWorkflowResponse response = workflowService.executeWorkflow(req);

        assertThat(response.symbol()).isEqualTo("AAPL");
        assertThat(response.status()).isEqualTo(PricingRequestStatus.COMPLETED);
        assertThat(response.computedPrice()).isCloseTo(10.4506, within(1e-3));
        assertThat(response.d1()).isCloseTo(0.35, within(1e-12));
        assertThat(response.d2()).isCloseTo(0.15, within(1e-12));
        assertThat(response.expired()).isFalse();
        verify(instrumentRepository).save(any(FinancialInstrument.class));
        verify(resultRepository).save(any(PricingResult.class));
    }

    @Test
    void doesNotPersistAnythingWhenEngineUnavailable() {
        PricingWorkflowRequest req = new PricingWorkflowRequest(
                null, "AAPL", EngineType.OFF_HEAP, OptionType.CALL,
                100.0, 100.0, 1.0, 0.05, 0.20, 0.0
        );

        assertThatThrownBy(() -> workflowService.executeWorkflow(req))
                .isInstanceOf(EngineUnavailableException.class);

        verify(instrumentRepository, never()).save(any());
        verify(requestRepository, never()).save(any());
        verify(resultRepository, never()).save(any());
    }

    @Test
    void doesNotPersistAnythingWhenInputsInvalid() {
        PricingWorkflowRequest req = new PricingWorkflowRequest(
                null, "AAPL", EngineType.HEAP, OptionType.CALL,
                -50.0, 100.0, 1.0, 0.05, 0.20, 0.0
        );

        assertThatThrownBy(() -> workflowService.executeWorkflow(req))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("spotPrice");

        verify(instrumentRepository, never()).save(any());
        verify(requestRepository, never()).save(any());
        verify(resultRepository, never()).save(any());
    }

    @Test
    void throwsResourceNotFoundWhenHistoryRequestMissing() {
        UUID missingId = UUID.randomUUID();
        when(requestRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workflowService.getHistoryByRequestId(missingId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
