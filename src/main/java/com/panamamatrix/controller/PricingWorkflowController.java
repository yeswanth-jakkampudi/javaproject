package com.panamamatrix.controller;

import com.panamamatrix.dto.PricingWorkflowRequest;
import com.panamamatrix.dto.PricingWorkflowResponse;
import com.panamamatrix.entity.PricingRequestStatus;
import com.panamamatrix.service.PricingWorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/**
 * Thin REST controller exposing the end-to-end transactional pricing workflow
 * and request/result pricing history backed by PostgreSQL.
 */
@RestController
@RequestMapping("/api/pricing")
@Tag(name = "Pricing Workflow & History", description = "Transactional validate -> save request -> calculate -> save result workflow and pricing history")
public class PricingWorkflowController {

    private final PricingWorkflowService workflowService;

    public PricingWorkflowController(PricingWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping("/workflow")
    @Operation(
            summary = "Execute transactional pricing workflow",
            description = "Validates inputs, saves PricingRequest, computes Black-Scholes price, saves linked PricingResult, and returns 201 Created."
    )
    public ResponseEntity<PricingWorkflowResponse> executeWorkflow(
            @Valid @RequestBody PricingWorkflowRequest request
    ) {
        PricingWorkflowResponse response = workflowService.executeWorkflow(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/pricing/history/{requestId}")
                .buildAndExpand(response.requestId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/history")
    @Operation(
            summary = "Get pricing history",
            description = "Returns paginated pricing requests with their associated calculated results."
    )
    public Page<PricingWorkflowResponse> getHistory(
            @RequestParam(required = false) UUID instrumentId,
            @RequestParam(required = false) PricingRequestStatus status,
            @PageableDefault(size = 20, sort = "requestedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return workflowService.getHistory(instrumentId, status, pageable);
    }

    @GetMapping("/history/{requestId}")
    @Operation(
            summary = "Get pricing history entry by request ID",
            description = "Returns a single pricing request and its associated calculated result."
    )
    public PricingWorkflowResponse getHistoryByRequestId(@PathVariable UUID requestId) {
        return workflowService.getHistoryByRequestId(requestId);
    }
}
