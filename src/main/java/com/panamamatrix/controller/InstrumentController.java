package com.panamamatrix.controller;

import com.panamamatrix.dto.InstrumentRequest;
import com.panamamatrix.dto.InstrumentResponse;
import com.panamamatrix.service.InstrumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/**
 * Thin REST controller providing CRUD endpoints for European option instruments.
 */
@RestController
@RequestMapping("/api/instruments")
@Tag(name = "Instruments", description = "Create, read, update, and delete European option instruments")
public class InstrumentController {

    private final InstrumentService instrumentService;

    public InstrumentController(InstrumentService instrumentService) {
        this.instrumentService = instrumentService;
    }

    @PostMapping
    @Operation(summary = "Create an instrument", description = "Validates and persists a new European option instrument.")
    public ResponseEntity<InstrumentResponse> create(@Valid @RequestBody InstrumentRequest request) {
        InstrumentResponse created = instrumentService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "List instruments", description = "Returns a paginated list of instruments, optionally filtered by symbol.")
    public Page<InstrumentResponse> list(
            @RequestParam(required = false) String symbol,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return instrumentService.list(symbol, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get instrument by ID", description = "Returns a single European option instrument by UUID.")
    public InstrumentResponse getById(@PathVariable UUID id) {
        return instrumentService.getById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an instrument", description = "Replaces all mutable fields of an existing European option instrument.")
    public InstrumentResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody InstrumentRequest request
    ) {
        return instrumentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an instrument", description = "Deletes an existing European option instrument by UUID.")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        instrumentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
