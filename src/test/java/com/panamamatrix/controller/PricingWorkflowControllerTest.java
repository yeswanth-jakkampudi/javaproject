package com.panamamatrix.controller;

import com.panamamatrix.dto.PricingWorkflowRequest;
import com.panamamatrix.dto.PricingWorkflowResponse;
import com.panamamatrix.entity.PricingRequestStatus;
import com.panamamatrix.exception.EngineUnavailableException;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;
import com.panamamatrix.service.PricingWorkflowService;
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

@WebMvcTest(PricingWorkflowController.class)
class PricingWorkflowControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PricingWorkflowService workflowService;

    private PricingWorkflowResponse sampleResponse(UUID reqId, UUID resId, UUID instId) {
        Instant now = Instant.parse("2026-12-26T11:30:00Z");
        return new PricingWorkflowResponse(
                reqId, resId, instId, "AAPL", EngineType.HEAP, OptionType.CALL,
                PricingRequestStatus.COMPLETED,
                100.0, 100.0, 1.0, 0.05, 0.20, 0.0,
                10.45058357, 0.35, 0.15, false, 1500L, now, now
        );
    }

    @Test
    void executesWorkflowAndReturns201WithLocation() throws Exception {
        UUID reqId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID resId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        UUID instId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

        when(workflowService.executeWorkflow(any(PricingWorkflowRequest.class)))
                .thenReturn(sampleResponse(reqId, resId, instId));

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

        mockMvc.perform(post("/api/pricing/workflow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/pricing/history/" + reqId))
                .andExpect(jsonPath("$.requestId").value(reqId.toString()))
                .andExpect(jsonPath("$.resultId").value(resId.toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.computedPrice").value(10.45058357));
    }

    @Test
    void rejectsInvalidWorkflowPayloadWith400() throws Exception {
        String payload = """
                {
                  "symbol": "AAPL",
                  "optionType": "CALL",
                  "spotPrice": -10.0,
                  "strikePrice": 100.0,
                  "timeToMaturityYears": 1.0,
                  "riskFreeRate": 0.05,
                  "volatility": 0.20
                }
                """;

        mockMvc.perform(post("/api/pricing/workflow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"));
    }

    @Test
    void returns501WhenRequestedEngineUnavailable() throws Exception {
        when(workflowService.executeWorkflow(any(PricingWorkflowRequest.class)))
                .thenThrow(new EngineUnavailableException(EngineType.OFF_HEAP, "Off-heap engine unavailable"));

        String payload = """
                {
                  "symbol": "AAPL",
                  "engineType": "OFF_HEAP",
                  "optionType": "CALL",
                  "spotPrice": 100.0,
                  "strikePrice": 100.0,
                  "timeToMaturityYears": 1.0,
                  "riskFreeRate": 0.05,
                  "volatility": 0.20
                }
                """;

        mockMvc.perform(post("/api/pricing/workflow")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.title").value("Pricing Engine Unavailable"));
    }

    @Test
    void listsPricingHistory() throws Exception {
        UUID reqId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID resId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        UUID instId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

        when(workflowService.getHistory(isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sampleResponse(reqId, resId, instId))));

        mockMvc.perform(get("/api/pricing/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].requestId").value(reqId.toString()))
                .andExpect(jsonPath("$.content[0].resultId").value(resId.toString()))
                .andExpect(jsonPath("$.content[0].status").value("COMPLETED"));
    }

    @Test
    void returns404WhenHistoryRequestMissing() throws Exception {
        UUID missingId = UUID.fromString("99999999-9999-9999-9999-999999999999");
        when(workflowService.getHistoryByRequestId(missingId))
                .thenThrow(new ResourceNotFoundException("PricingRequest not found: " + missingId));

        mockMvc.perform(get("/api/pricing/history/{requestId}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }
}
