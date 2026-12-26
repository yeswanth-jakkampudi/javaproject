package com.panamamatrix.controller;

import com.panamamatrix.dto.SinglePriceRequest;
import com.panamamatrix.dto.SinglePriceResponse;
import com.panamamatrix.exception.EngineUnavailableException;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;
import com.panamamatrix.service.PricingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PricingController.class)
class PricingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PricingService pricingService;

    @Test
    void pricesValidSingleOptionRequest() throws Exception {
        when(pricingService.priceSingle(any(SinglePriceRequest.class)))
                .thenReturn(new SinglePriceResponse(
                        OptionType.CALL, EngineType.HEAP, 10.45058357, 0.35, 0.15, false, 1200L));

        String payload = """
                {
                  "optionType": "CALL",
                  "spotPrice": 100.0,
                  "strikePrice": 100.0,
                  "timeToMaturityYears": 1.0,
                  "riskFreeRate": 0.05,
                  "volatility": 0.20
                }
                """;

        mockMvc.perform(post("/api/v1/pricing/single")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.optionType").value("CALL"))
                .andExpect(jsonPath("$.engineType").value("HEAP"))
                .andExpect(jsonPath("$.computedPrice").value(10.45058357))
                .andExpect(jsonPath("$.expired").value(false));
    }

    @Test
    void acceptsExpiredOptionWithZeroMaturity() throws Exception {
        when(pricingService.priceSingle(any(SinglePriceRequest.class)))
                .thenReturn(new SinglePriceResponse(
                        OptionType.CALL, EngineType.HEAP, 20.0, null, null, true, 400L));

        String payload = """
                {
                  "optionType": "CALL",
                  "spotPrice": 120.0,
                  "strikePrice": 100.0,
                  "timeToMaturityYears": 0.0,
                  "riskFreeRate": 0.05,
                  "volatility": 0.20
                }
                """;

        mockMvc.perform(post("/api/v1/pricing/single")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.computedPrice").value(20.0))
                .andExpect(jsonPath("$.expired").value(true));
    }

    @Test
    void returnsProblemDetailOnInvalidSpotPrice() throws Exception {
        String payload = """
                {
                  "optionType": "CALL",
                  "spotPrice": -10.0,
                  "strikePrice": 100.0,
                  "timeToMaturityYears": 1.0,
                  "riskFreeRate": 0.05,
                  "volatility": 0.20
                }
                """;

        mockMvc.perform(post("/api/v1/pricing/single")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("spotPrice"));
    }

    @Test
    void returns501WhenEngineUnavailable() throws Exception {
        when(pricingService.priceSingle(any(SinglePriceRequest.class)))
                .thenThrow(new EngineUnavailableException(
                        EngineType.OFF_HEAP,
                        "Off-heap FFM engine is planned for Week 2."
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

        mockMvc.perform(post("/api/v1/pricing/single")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.title").value("Pricing Engine Unavailable"))
                .andExpect(jsonPath("$.engineType").value("OFF_HEAP"));
    }
}
