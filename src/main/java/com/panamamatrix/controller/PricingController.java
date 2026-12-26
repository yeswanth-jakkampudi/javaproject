package com.panamamatrix.controller;

import com.panamamatrix.dto.SinglePriceRequest;
import com.panamamatrix.dto.SinglePriceResponse;
import com.panamamatrix.service.PricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin REST controller delegating single-option pricing requests to {@link PricingService}.
 */
@RestController
@RequestMapping("/api/v1/pricing")
@Tag(name = "Pricing", description = "Single-contract Black-Scholes-Merton European option pricing")
public class PricingController {

    private final PricingService pricingService;

    public PricingController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @PostMapping("/single")
    @Operation(
            summary = "Price a single European option",
            description = "Prices a Call or Put option using the requested engine (defaults to HEAP)."
    )
    public SinglePriceResponse priceSingle(@Valid @RequestBody SinglePriceRequest request) {
        return pricingService.priceSingle(request);
    }
}
