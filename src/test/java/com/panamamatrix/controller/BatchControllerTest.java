package com.panamamatrix.controller;

import com.panamamatrix.dto.BatchSummaryResponse;
import com.panamamatrix.entity.BatchStatus;
import com.panamamatrix.exception.ResourceNotFoundException;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.service.BatchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BatchController.class)
class BatchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BatchService batchService;

    @Test
    void returnsBatchSummaryById() throws Exception {
        UUID id = UUID.randomUUID();
        when(batchService.getBatch(id)).thenReturn(new BatchSummaryResponse(
                id, "sample-batch", EngineType.HEAP, BatchStatus.COMPLETED,
                10, 15000L, 4L, 0L, true, Instant.parse("2026-12-26T10:00:00Z")));

        mockMvc.perform(get("/api/v1/batches/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.batchName").value("sample-batch"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void returns404WhenBatchMissing() throws Exception {
        UUID id = UUID.randomUUID();
        when(batchService.getBatch(id))
                .thenThrow(new ResourceNotFoundException("Pricing batch not found: " + id));

        mockMvc.perform(get("/api/v1/batches/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }
}
