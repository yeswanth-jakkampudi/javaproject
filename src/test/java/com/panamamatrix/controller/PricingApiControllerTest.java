package com.panamamatrix.controller;

import com.panamamatrix.dto.PricingCalculateRequest;
import com.panamamatrix.dto.PricingCalculationResponse;
import com.panamamatrix.exception.EngineUnavailableException;
import com.panamamatrix.exception.InvalidOptionException;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;
import com.panamamatrix.service.PricingCalculationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PricingApiController.class)
class PricingApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PricingCalculationService calculationService;

    private PricingCalculationResponse sampleResult(UUID id, UUID instrumentId) {
        return new PricingCalculationResponse(
                id,
                instrumentId,
                "AAPL",
                OptionType.CALL,
                EngineType.HEAP,
                100.0,
                100.0,
                1.0,
                0.05,
                0.20,
                0.0,
                10.45058357,
                0.35,
                0.15,
                false,
                1200L,
                Instant.parse("2026-12-26T10:00:00Z")
        );
    }

    @Test
    void calculatesAndReturns201WithLocation() throws Exception {
        UUID id = UUID.fromString("22222222-2222-2222-2222-222222222222");
        when(calculationService.calculateAndSave(any(PricingCalculateRequest.class)))
                .thenReturn(sampleResult(id, null));

        String payload = """
                {
                  "symbol": "AAPL",
                  "optionType": "CALL",
                  "spotPrice": 100.0,
                  "strikePrice": 100.0,
                  "timeToMaturityYears": 1.0,
                  "riskFreeRate": 0.05,
                  "volatility": 0.20
                }
                """;

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/pricing/results/" + id))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.computedPrice").value(10.45058357))
                .andExpect(jsonPath("$.engineType").value("HEAP"));
    }

    @Test
    void rejectsInvalidVolatilityWith400() throws Exception {
        String payload = """
                {
                  "optionType": "CALL",
                  "spotPrice": 100.0,
                  "strikePrice": 100.0,
                  "timeToMaturityYears": 1.0,
                  "riskFreeRate": 0.05,
                  "volatility": -0.10
                }
                """;

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("volatility"));
    }

    @Test
    void returns400WhenDirectInputsMissing() throws Exception {
        when(calculationService.calculateAndSave(any(PricingCalculateRequest.class)))
                .thenThrow(new InvalidOptionException("optionType is required when instrumentId is not provided"));

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Option Contract"));
    }

    @Test
    void listsPricingResults() throws Exception {
        UUID id = UUID.fromString("22222222-2222-2222-2222-222222222222");
        when(calculationService.listResults(isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sampleResult(id, null))));

        mockMvc.perform(get("/api/pricing/results"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.content[0].computedPrice").value(10.45058357));
    }

    @Test
    void getsPricingResultById() throws Exception {
        UUID id = UUID.fromString("22222222-2222-2222-2222-222222222222");
        when(calculationService.getResultById(id)).thenReturn(sampleResult(id, null));

        mockMvc.perform(get("/api/pricing/results/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.optionType").value("CALL"));
    }

    @Test
    void returns404WhenResultNotFound() throws Exception {
        UUID id = UUID.fromString("99999999-9999-9999-9999-999999999999");
        when(calculationService.getResultById(id))
                .thenThrow(new ResourceNotFoundException("Pricing result not found: " + id));

        mockMvc.perform(get("/api/pricing/results/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }

    @Test
    void returns501WhenEngineUnavailable() throws Exception {
        when(calculationService.calculateAndSave(any(PricingCalculateRequest.class)))
                .thenThrow(new EngineUnavailableException(
                        EngineType.OFF_HEAP,
                        "Off-heap FFM engine is not yet implemented."
                ));

        String payload = """
                {
                  "optionType": "PUT",
                  "engineType": "OFF_HEAP",
                  "spotPrice": 100.0,
                  "strikePrice": 100.0,
                  "timeToMaturityYears": 1.0,
                  "riskFreeRate": 0.05,
                  "volatility": 0.20
                }
                """;

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.title").value("Pricing Engine Unavailable"));
    }
}
