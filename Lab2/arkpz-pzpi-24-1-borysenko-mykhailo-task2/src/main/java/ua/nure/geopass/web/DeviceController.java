package ua.nure.geopass.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ua.nure.geopass.dto.*;
import ua.nure.geopass.service.*;

/** Devices and their measurements. */
@Tag(name = "Devices", description = "Device registration and measurement intake")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DeviceController {
    private final MeasurementService service;

    @Operation(summary = "Register a device (ADMIN)",
            description = "The response contains the device key. It is shown only once.")
    @SecurityRequirement(name = "bearer")
    @PostMapping("/devices")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceResponse register(@Valid @RequestBody DeviceRequest request) {
        return service.registerDevice(request);
    }

    @Operation(summary = "Rotate a device key (ADMIN)",
            description = "The replacement key is returned once and is never stored in plain text.")
    @SecurityRequirement(name = "bearer")
    @PostMapping("/devices/{id}/rotate-key")
    @PreAuthorize("hasRole('ADMIN')")
    public DeviceResponse rotateKey(@PathVariable java.util.UUID id) {
        return service.rotateDeviceKey(id);
    }

    @Operation(summary = "Send a measurement packet (device)",
            description = "Authenticated by the X-Device-Serial and X-Device-Key headers. "
                    + "Resending the same packetId is safe and returns 200 without creating a duplicate.")
    @ApiResponse(responseCode = "201", description = "New measurement stored")
    @ApiResponse(responseCode = "200", description = "Duplicate packet, nothing stored")
    @ApiResponse(responseCode = "401", description = "Unknown device or wrong key")
    @ApiResponse(responseCode = "404", description = "No sample has this tag")
    @ApiResponse(responseCode = "409", description = "The sample state does not allow measuring")
    @PostMapping("/measurements")
    public ResponseEntity<Void> accept(
            @RequestHeader("X-Device-Serial") String serial,
            @RequestHeader("X-Device-Key") String key,
            @Valid @RequestBody MeasurementRequest request) {
        boolean created = service.accept(serial, key, request);
        return ResponseEntity.status(created ? HttpStatus.CREATED : HttpStatus.OK).build();
    }
}
