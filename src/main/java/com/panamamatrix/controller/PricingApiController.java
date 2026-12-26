package com.panamamatrix.controller;

import com.panamamatrix.dto.PricingCalculateRequest;
import com.panamamatrix.dto.PricingCalculationResponse;
import com.panamamatrix.service.PricingCalculationService;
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
 * Thin REST controller for calculating and retrieving persisted Black-Scholes pricing results.
 */
@RestController
@RequestMapping("/api/pricing")
@Tag(name = "Pricing Calculations", description = "Calculate and retrieve persisted Black-Scholes-Merton pricing results")
public class PricingApiController {

    private final PricingCalculationService calculationService;

    public PricingApiController(PricingCalculationService calculationService) {
        this.calculationService = calculationService;
    }

    @PostMapping("/calculate")
    @Operation(
            summary = "Calculate and persist an option price",
            description = "Prices either a saved instrument (via instrumentId) or direct option parameters, persists the result, and returns 201 Created."
    )
    public ResponseEntity<PricingCalculationResponse> calculate(
            @Valid @RequestBody PricingCalculateRequest request
    ) {
        PricingCalculationResponse created = calculationService.calculateAndSave(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/pricing/results/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/results")
    @Operation(
            summary = "List pricing results",
            description = "Returns a paginated list of persisted pricing calculation results, optionally filtered by instrumentId."
    )
    public Page<PricingCalculationResponse> listResults(
            @RequestParam(required = false) UUID instrumentId,
            @PageableDefault(size = 20, sort = "calculatedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return calculationService.listResults(instrumentId, pageable);
    }

    @GetMapping("/results/{id}")
    @Operation(
            summary = "Get pricing result by ID",
            description = "Returns a single persisted pricing calculation result by UUID."
    )
    public PricingCalculationResponse getResultById(@PathVariable UUID id) {
        return calculationService.getResultById(id);
    }
}
