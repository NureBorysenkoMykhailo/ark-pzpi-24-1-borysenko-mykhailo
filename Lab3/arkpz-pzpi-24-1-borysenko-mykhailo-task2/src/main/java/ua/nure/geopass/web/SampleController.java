package ua.nure.geopass.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ua.nure.geopass.domain.SampleState;
import ua.nure.geopass.dto.*;
import ua.nure.geopass.service.*;

/** Sample passports. */
@Tag(name = "Samples", description = "Sample passports, states, journal and measurements")
@RestController
@RequestMapping("/api/v1/samples")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class SampleController {
    private static final String CAN_EDIT = "hasAnyRole('ADMIN','CURATOR')";

    private final SampleService samples;

    @Operation(summary = "Search samples",
            description = "Filters by text in the code or name, by state and by batch. "
                    + "Paged; the page size is limited to 100.")
    @ApiResponse(responseCode = "400", description = "Unknown sort property")
    @GetMapping
    public PagedModel<SampleResponse> search(
            @Parameter(description = "Text to look for in the code or name") @RequestParam(required = false) String q,
            @RequestParam(required = false) SampleState state,
            @RequestParam(required = false) UUID batchId,
            @ParameterObject @PageableDefault(size = 20, sort = "code") Pageable page) {
        return new PagedModel<>(samples.search(q, state, batchId, page));
    }

    @Operation(summary = "Get a sample passport")
    @ApiResponse(responseCode = "404", description = "Sample not found")
    @GetMapping("/{id}")
    public SampleResponse get(@PathVariable UUID id) {
        return samples.get(id);
    }

    @Operation(summary = "Register a sample (CURATOR)",
            description = "The new sample is in the REGISTERED state.")
    @ApiResponse(responseCode = "404", description = "Batch or sample type not found")
    @ApiResponse(responseCode = "409", description = "A sample with this code already exists")
    @PostMapping
    @PreAuthorize(CAN_EDIT)
    @ResponseStatus(HttpStatus.CREATED)
    public SampleResponse create(@Valid @RequestBody SampleRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return samples.create(request, userId(jwt));
    }

    @Operation(summary = "Edit a sample passport (CURATOR)",
            description = "The request must contain the version that was read; otherwise 409 is returned.")
    @ApiResponse(responseCode = "409", description = "The sample was changed by someone else")
    @PutMapping("/{id}")
    @PreAuthorize(CAN_EDIT)
    public SampleResponse update(@PathVariable UUID id,
            @Valid @RequestBody SampleUpdateRequest request, @AuthenticationPrincipal Jwt jwt) {
        return samples.update(id, request, userId(jwt));
    }

    @Operation(summary = "Attach an NFC tag or QR code (CURATOR)",
            description = "Allowed only in the REGISTERED state; moves the sample to MARKED.")
    @ApiResponse(responseCode = "409", description = "Transition not allowed or tag already used")
    @PostMapping("/{id}/tag")
    @PreAuthorize(CAN_EDIT)
    public SampleResponse assignTag(@PathVariable UUID id,
            @Valid @RequestBody TagRequest request, @AuthenticationPrincipal Jwt jwt) {
        return samples.assignTag(id, request.tagCode(), userId(jwt));
    }

    @Operation(summary = "Store or write off a sample (CURATOR)",
            description = "Accepts only the types STORE and WRITE_OFF.")
    @ApiResponse(responseCode = "400", description = "Operation type is not allowed")
    @ApiResponse(responseCode = "409", description = "Transition not allowed from the current state")
    @PostMapping("/{id}/operations")
    @PreAuthorize(CAN_EDIT)
    public SampleResponse apply(@PathVariable UUID id,
            @Valid @RequestBody OperationRequest request, @AuthenticationPrincipal Jwt jwt) {
        return samples.apply(id, request, userId(jwt));
    }

    @Operation(summary = "Get the operation journal of a sample")
    @GetMapping("/{id}/operations")
    public List<OperationResponse> history(@PathVariable UUID id) {
        return samples.history(id);
    }

    @Operation(summary = "Get the latest 100 measurements of a sample")
    @GetMapping("/{id}/measurements")
    public List<MeasurementResponse> measurements(@PathVariable UUID id) {
        return samples.measurements(id);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
