package com.panamamatrix.controller;

import com.panamamatrix.dto.EngineInfoResponse;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.service.PricingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EngineController.class)
class EngineControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PricingService pricingService;

    @Test
    void listsAllEnginesWithAvailability() throws Exception {
        when(pricingService.listEngines()).thenReturn(List.of(
                new EngineInfoResponse(EngineType.HEAP, true, "Heap baseline", null),
                new EngineInfoResponse(EngineType.OFF_HEAP, false, "Off-heap FFM", "Planned for Week 2")
        ));

        mockMvc.perform(get("/api/v1/engines"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].engineType").value("HEAP"))
                .andExpect(jsonPath("$[0].available").value(true))
                .andExpect(jsonPath("$[1].engineType").value("OFF_HEAP"))
                .andExpect(jsonPath("$[1].available").value(false));
    }
}
