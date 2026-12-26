package com.panamamatrix.controller;

import com.panamamatrix.dto.EngineInfoResponse;
import com.panamamatrix.service.PricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Thin REST controller exposing available pricing engines and capabilities.
 */
@RestController
@RequestMapping("/api/v1/engines")
@Tag(name = "Engines", description = "Discover registered pricing engines and availability")
public class EngineController {

    private final PricingService pricingService;

    public EngineController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @GetMapping
    @Operation(summary = "List pricing engines", description = "Lists all engine types and whether each backend is active.")
    public List<EngineInfoResponse> listEngines() {
        return pricingService.listEngines();
    }
}
