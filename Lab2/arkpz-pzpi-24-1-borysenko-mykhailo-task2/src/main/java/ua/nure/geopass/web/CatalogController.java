package ua.nure.geopass.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ua.nure.geopass.dto.*;
import ua.nure.geopass.service.*;

/** Reference data and batches. */
@Tag(name = "Catalog", description = "Places of origin, sample types and batches")
@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class CatalogController {
    private static final String CAN_EDIT = "hasAnyRole('ADMIN','CURATOR')";

    private final CatalogService catalog;

    @Operation(summary = "List places of origin")
    @GetMapping("/origin-places")
    public List<PlaceDto> places() {
        return catalog.places();
    }

    @Operation(summary = "Create a place of origin (CURATOR)")
    @PostMapping("/origin-places")
    @PreAuthorize(CAN_EDIT)
    @ResponseStatus(HttpStatus.CREATED)
    public PlaceDto createPlace(@Valid @RequestBody PlaceDto request) {
        return catalog.createPlace(request);
    }

    @Operation(summary = "List sample types")
    @GetMapping("/sample-types")
    public List<SampleTypeDto> types() {
        return catalog.types();
    }

    @Operation(summary = "Create a sample type (CURATOR)",
            description = "Minimum values must not exceed maximum values.")
    @PostMapping("/sample-types")
    @PreAuthorize(CAN_EDIT)
    @ResponseStatus(HttpStatus.CREATED)
    public SampleTypeDto createType(@Valid @RequestBody SampleTypeDto request) {
        return catalog.createType(request);
    }

    @Operation(summary = "List batches")
    @GetMapping("/batches")
    public List<BatchDto> batches() {
        return catalog.batches();
    }

    @Operation(summary = "Get a batch")
    @ApiResponse(responseCode = "404", description = "Batch not found")
    @GetMapping("/batches/{id}")
    public BatchDto batch(@PathVariable UUID id) {
        return catalog.batch(id);
    }

    @Operation(summary = "Create a batch (CURATOR)")
    @ApiResponse(responseCode = "404", description = "Place of origin not found")
    @ApiResponse(responseCode = "409", description = "A batch with this code already exists")
    @PostMapping("/batches")
    @PreAuthorize(CAN_EDIT)
    @ResponseStatus(HttpStatus.CREATED)
    public BatchDto createBatch(@Valid @RequestBody BatchDto request) {
        return catalog.createBatch(request);
    }
}
