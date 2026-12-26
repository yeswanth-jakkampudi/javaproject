package com.panamamatrix.service;

import com.panamamatrix.dto.EngineInfoResponse;
import com.panamamatrix.dto.SinglePriceRequest;
import com.panamamatrix.dto.SinglePriceResponse;
import com.panamamatrix.pricing.EngineDescriptor;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionContract;
import com.panamamatrix.pricing.OptionType;
import com.panamamatrix.pricing.PricingEngine;
import com.panamamatrix.pricing.PricingEngineFactory;
import com.panamamatrix.pricing.PricingOutput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingServiceTest {

    @Mock
    private PricingEngineFactory engineFactory;

    @Mock
    private PricingEngine pricingEngine;

    @InjectMocks
    private PricingService pricingService;

    @Test
    void priceSingleDelegatesToDefaultHeapEngineAndMapsResponse() {
        SinglePriceRequest request = new SinglePriceRequest(
                OptionType.CALL, null, 100.0, 100.0, 1.0, 0.05, 0.20, null);
        when(engineFactory.resolve(EngineType.HEAP)).thenReturn(pricingEngine);
        when(pricingEngine.priceSingle(any(OptionContract.class)))
                .thenReturn(new PricingOutput(10.4506, 0.35, 0.15));

        SinglePriceResponse response = pricingService.priceSingle(request);

        assertThat(response.engineType()).isEqualTo(EngineType.HEAP);
        assertThat(response.optionType()).isEqualTo(OptionType.CALL);
        assertThat(response.computedPrice()).isEqualTo(10.4506);
        assertThat(response.computeDurationNs()).isGreaterThanOrEqualTo(0L);
        verify(engineFactory).resolve(EngineType.HEAP);
    }

    @Test
    void listEnginesMapsDescriptorsToDtos() {
        when(engineFactory.listAllEngines()).thenReturn(List.of(
                new EngineDescriptor(EngineType.HEAP, true, "Heap baseline", null)
        ));

        List<EngineInfoResponse> result = pricingService.listEngines();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).engineType()).isEqualTo(EngineType.HEAP);
        assertThat(result.get(0).available()).isTrue();
    }
}
