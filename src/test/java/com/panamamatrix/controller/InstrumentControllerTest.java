package com.panamamatrix.controller;

import com.panamamatrix.dto.InstrumentRequest;
import com.panamamatrix.dto.InstrumentResponse;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.OptionType;
import com.panamamatrix.service.InstrumentService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InstrumentController.class)
class InstrumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InstrumentService instrumentService;

    private InstrumentResponse sampleResponse(UUID id) {
        Instant now = Instant.parse("2026-12-26T10:00:00Z");
        return new InstrumentResponse(
                id, "AAPL", OptionType.CALL, 100.0, 100.0, 1.0, 0.05, 0.20, 0.0, now, now
        );
    }

    @Test
    void createsInstrumentAndReturns201WithLocation() throws Exception {
        UUID id = UUID.fromString("11111111-1111-1111-1111-111111111111");
        when(instrumentService.create(any(InstrumentRequest.class))).thenReturn(sampleResponse(id));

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

        mockMvc.perform(post("/api/instruments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/instruments/" + id))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.symbol").value("AAPL"))
                .andExpect(jsonPath("$.optionType").value("CALL"));
    }

    @Test
    void listsInstrumentsPaginated() throws Exception {
        UUID id = UUID.fromString("11111111-1111-1111-1111-111111111111");
        when(instrumentService.list(isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sampleResponse(id))));

        mockMvc.perform(get("/api/instruments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.content[0].symbol").value("AAPL"));
    }

    @Test
    void getsInstrumentById() throws Exception {
        UUID id = UUID.fromString("11111111-1111-1111-1111-111111111111");
        when(instrumentService.getById(id)).thenReturn(sampleResponse(id));

        mockMvc.perform(get("/api/instruments/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.spotPrice").value(100.0));
    }

    @Test
    void returns404WhenInstrumentMissing() throws Exception {
        UUID id = UUID.fromString("99999999-9999-9999-9999-999999999999");
        when(instrumentService.getById(id))
                .thenThrow(new ResourceNotFoundException("Instrument not found: " + id));

        mockMvc.perform(get("/api/instruments/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }

    @Test
    void returns400OnInvalidUuidPathVariable() throws Exception {
        mockMvc.perform(get("/api/instruments/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Parameter"));
    }

    @Test
    void updatesInstrument() throws Exception {
        UUID id = UUID.fromString("11111111-1111-1111-1111-111111111111");
        Instant now = Instant.parse("2026-12-26T10:05:00Z");
        when(instrumentService.update(eq(id), any(InstrumentRequest.class)))
                .thenReturn(new InstrumentResponse(
                        id, "AAPL", OptionType.PUT, 105.0, 100.0, 0.5, 0.05, 0.25, 0.01, now, now
                ));

        String payload = """
                {
                  "symbol": "AAPL",
                  "optionType": "PUT",
                  "spotPrice": 105.0,
                  "strikePrice": 100.0,
                  "timeToMaturityYears": 0.5,
                  "riskFreeRate": 0.05,
                  "volatility": 0.25,
                  "dividendYield": 0.01
                }
                """;

        mockMvc.perform(put("/api/instruments/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.optionType").value("PUT"))
                .andExpect(jsonPath("$.spotPrice").value(105.0));
    }

    @Test
    void deletesInstrumentAndReturns204() throws Exception {
        UUID id = UUID.fromString("11111111-1111-1111-1111-111111111111");
        doNothing().when(instrumentService).delete(id);

        mockMvc.perform(delete("/api/instruments/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteMissingInstrumentReturns404() throws Exception {
        UUID id = UUID.fromString("99999999-9999-9999-9999-999999999999");
        doThrow(new ResourceNotFoundException("Instrument not found: " + id))
                .when(instrumentService).delete(id);

        mockMvc.perform(delete("/api/instruments/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }

    @Test
    void rejectsInvalidInstrumentPayload() throws Exception {
        String payload = """
                {
                  "symbol": "",
                  "optionType": "CALL",
                  "spotPrice": -5.0,
                  "strikePrice": 100.0,
                  "timeToMaturityYears": 1.0,
                  "riskFreeRate": 0.05,
                  "volatility": 0.20
                }
                """;

        mockMvc.perform(post("/api/instruments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }
}
