package com.panamamatrix.controller;

import com.panamamatrix.dto.BatchSummaryResponse;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.service.BatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Thin REST controller exposing read-only pricing batch run history.
 */
@RestController
@RequestMapping("/api/v1/batches")
@Tag(name = "Batches", description = "Query persisted pricing batch summaries")
public class BatchController {

    private final BatchService batchService;

    public BatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    @GetMapping
    @Operation(summary = "List pricing batches", description = "Paginated list of pricing batch runs, optionally filtered by engine type.")
    public Page<BatchSummaryResponse> listBatches(
            @RequestParam(required = false) EngineType engineType,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return batchService.listBatches(engineType, pageable);
    }

    @GetMapping("/{batchId}")
    @Operation(summary = "Get batch summary", description = "Fetch summary metadata and metrics for a single pricing batch.")
    public BatchSummaryResponse getBatch(@PathVariable UUID batchId) {
        return batchService.getBatch(batchId);
    }
}
