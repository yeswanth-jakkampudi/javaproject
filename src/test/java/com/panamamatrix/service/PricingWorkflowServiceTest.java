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

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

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

    @Test
    void getHistoryFiltersByBothInstrumentAndStatusAndBatchesResultLookup() {
        UUID instrumentId = UUID.randomUUID();
        UUID requestId1 = UUID.randomUUID();
        UUID requestId2 = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20);

        FinancialInstrument instrument = new FinancialInstrument(
                "AAPL", OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0);
        ReflectionTestUtils.setField(instrument, "id", instrumentId);

        PricingRequest req1 = new PricingRequest(
                instrument, EngineType.HEAP, OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0);
        ReflectionTestUtils.setField(req1, "id", requestId1);
        PricingRequest req2 = new PricingRequest(
                instrument, EngineType.HEAP, OptionType.CALL, 105.0, 100.0, 1.0, 0.05, 0.20, 0.0);
        ReflectionTestUtils.setField(req2, "id", requestId2);

        PricingResult res1 = new PricingResult(req1, 10.45, 0.35, 0.15, false, 1000L);
        PricingResult res2 = new PricingResult(req2, 13.20, 0.55, 0.35, false, 1200L);

        when(requestRepository.findByInstrumentIdAndStatus(instrumentId, PricingRequestStatus.COMPLETED, pageable))
                .thenReturn(new PageImpl<>(List.of(req1, req2), pageable, 2));
        when(resultRepository.findByPricingRequestIdIn(List.of(requestId1, requestId2)))
                .thenReturn(List.of(res1, res2));

        Page<PricingWorkflowResponse> history =
                workflowService.getHistory(instrumentId, PricingRequestStatus.COMPLETED, pageable);

        assertThat(history.getTotalElements()).isEqualTo(2);
        assertThat(history.getContent()).extracting(PricingWorkflowResponse::computedPrice)
                .containsExactly(10.45, 13.20);
        verify(requestRepository).findByInstrumentIdAndStatus(instrumentId, PricingRequestStatus.COMPLETED, pageable);
        verify(resultRepository).findByPricingRequestIdIn(List.of(requestId1, requestId2));
        verify(resultRepository, never()).findByPricingRequestId(any());
    }
}
