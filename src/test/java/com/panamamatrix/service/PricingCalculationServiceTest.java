package com.panamamatrix.service;

import com.panamamatrix.dto.PricingCalculateRequest;
import com.panamamatrix.dto.PricingCalculationResponse;
import com.panamamatrix.entity.InstrumentEntity;
import com.panamamatrix.entity.PricingCalculationEntity;
import com.panamamatrix.exception.InvalidOptionException;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.HeapBlackScholesEngine;
import com.panamamatrix.pricing.OptionType;
import com.panamamatrix.pricing.PricingEngineFactory;
import com.panamamatrix.repository.PricingCalculationRepository;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingCalculationServiceTest {

    @Mock
    private InstrumentService instrumentService;

    @Mock
    private PricingCalculationRepository calculationRepository;

    private PricingCalculationService service;

    @BeforeEach
    void setUp() {
        PricingEngineFactory factory = new PricingEngineFactory(List.of(new HeapBlackScholesEngine()));
        service = new PricingCalculationService(factory, instrumentService, calculationRepository);
    }

    @Test
    void calculatesAndPersistsDirectCallOption() {
        when(calculationRepository.save(any(PricingCalculationEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PricingCalculateRequest request = new PricingCalculateRequest(
                null, "aapl", OptionType.CALL, EngineType.HEAP, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0
        );

        PricingCalculationResponse response = service.calculateAndSave(request);

        assertThat(response.symbol()).isEqualTo("AAPL");
        assertThat(response.optionType()).isEqualTo(OptionType.CALL);
        assertThat(response.engineType()).isEqualTo(EngineType.HEAP);
        assertThat(response.computedPrice()).isCloseTo(10.4506, within(1e-3));
        assertThat(response.d1()).isCloseTo(0.35, within(1e-12));
        assertThat(response.d2()).isCloseTo(0.15, within(1e-12));
        assertThat(response.expired()).isFalse();
    }

    @Test
    void calculatesFromSavedInstrumentId() {
        UUID instrumentId = UUID.randomUUID();
        InstrumentEntity instrument = new InstrumentEntity(
                "MSFT", OptionType.PUT, 42.0, 40.0, 0.5, 0.10, 0.20, 0.0
        );
        when(instrumentService.findEntityOrThrow(instrumentId)).thenReturn(instrument);
        when(calculationRepository.save(any(PricingCalculationEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PricingCalculateRequest request = new PricingCalculateRequest(
                instrumentId, null, null, null, null, null, null, null, null, null
        );

        PricingCalculationResponse response = service.calculateAndSave(request);

        assertThat(response.instrumentId()).isEqualTo(instrumentId);
        assertThat(response.symbol()).isEqualTo("MSFT");
        assertThat(response.optionType()).isEqualTo(OptionType.PUT);
        assertThat(response.computedPrice()).isCloseTo(0.8086, within(1e-3));
    }

    @Test
    void throwsInvalidOptionExceptionWhenDirectFieldsMissing() {
        PricingCalculateRequest request = new PricingCalculateRequest(
                null, "AAPL", null, null, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0
        );

        assertThatThrownBy(() -> service.calculateAndSave(request))
                .isInstanceOf(InvalidOptionException.class)
                .hasMessageContaining("optionType");
    }

    @Test
    void throwsResourceNotFoundWhenResultIdMissing() {
        UUID id = UUID.randomUUID();
        when(calculationRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getResultById(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(id.toString());
    }
}
