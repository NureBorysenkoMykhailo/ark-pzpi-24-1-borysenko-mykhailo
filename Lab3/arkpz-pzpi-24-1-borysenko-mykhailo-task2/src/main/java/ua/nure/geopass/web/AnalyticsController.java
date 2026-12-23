package ua.nure.geopass.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ua.nure.geopass.dto.*;
import ua.nure.geopass.service.*;

@Tag(name = "Analytics", description = "Batch balance, moisture, sample comparisons and measurement aggregates")
@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class AnalyticsController {
    private static final String CAN_EDIT = "hasAnyRole('ADMIN','CURATOR')";
    private final BatchAnalyticsService batches;
    private final MoistureService moisture;
    private final SampleAnalyticsService samples;

    @Operation(summary = "Calculate batch mass balance using latest sample measurements",
            description = "lossTolerance is a fraction (0.01 means 1%). Incomplete batches omit delta and discrepancy.")
    @ApiResponse(responseCode = "404", description = "Batch not found")
    @GetMapping("/batches/{id}/balance")
    public BatchBalanceResponse balance(@PathVariable UUID id) {
        return batches.balance(id);
    }

    @Operation(summary = "Record a curator explanation for a discrepant batch balance")
    @ApiResponse(responseCode = "409", description = "Batch is incomplete or has no discrepancy")
    @PostMapping("/batches/{id}/balance/explanations")
    @PreAuthorize(CAN_EDIT)
    public BatchBalanceResponse explain(@PathVariable UUID id,
            @Valid @RequestBody BatchExplanationRequest request, @AuthenticationPrincipal Jwt jwt) {
        return batches.explain(id, request.explanation(), userId(jwt));
    }

    @Operation(summary = "Record wet and dry mass and calculate moisture percentage")
    @ApiResponse(responseCode = "400", description = "Wet/dry mass pair is invalid")
    @PostMapping("/samples/{id}/moisture")
    @PreAuthorize(CAN_EDIT)
    @ResponseStatus(HttpStatus.CREATED)
    public MoistureResponse recordMoisture(@PathVariable UUID id,
            @Valid @RequestBody MoistureRequest request, @AuthenticationPrincipal Jwt jwt) {
        return moisture.record(id, request, userId(jwt));
    }

    @Operation(summary = "List moisture records for a sample")
    @GetMapping("/samples/{id}/moisture")
    public List<MoistureResponse> moistureHistory(@PathVariable UUID id) {
        return moisture.history(id);
    }

    @Operation(summary = "Calculate dry mass from wet mass and moisture percentage")
    @PostMapping("/moisture/dry-mass")
    @PreAuthorize(CAN_EDIT)
    public BigDecimal dryMass(@Valid @RequestBody DryMassRequest request) {
        return moisture.calculateDryMass(request.wetMassG(), request.moisturePct());
    }

    @Operation(summary = "Compare two samples using latest mass/moisture/storage readings and violation time")
    @GetMapping("/samples/compare")
    public SampleComparisonResponse compare(@RequestParam UUID firstSampleId,
            @RequestParam UUID secondSampleId) {
        return samples.compare(firstSampleId, secondSampleId);
    }

    @Operation(summary = "Get sample storage-condition violation episodes")
    @GetMapping("/samples/{id}/storage-violations")
    public List<StorageViolationResponse> violations(@PathVariable UUID id) {
        return samples.violations(id);
    }

    @Operation(summary = "Get UTC daily measurement aggregates, optionally filtered by sample or batch",
            description = "The interval is [from,to), and is limited to 366 days. Batch totals and per-sample rows are returned.")
    @GetMapping("/measurements/aggregates")
    public List<MeasurementAggregateResponse> aggregates(
            @RequestParam(required = false) UUID sampleId,
            @RequestParam(required = false) UUID batchId,
            @Parameter(description = "Inclusive UTC instant") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @Parameter(description = "Exclusive UTC instant") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return samples.aggregates(sampleId, batchId, from, to);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}

