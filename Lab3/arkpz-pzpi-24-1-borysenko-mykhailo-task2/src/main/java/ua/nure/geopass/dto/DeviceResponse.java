package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.util.UUID;
import ua.nure.geopass.domain.*;

/** Registered device. The key is shown only once. */
public record DeviceResponse(UUID id, String serial,
        @Schema(description = "Secret key of the device; store it, it cannot be shown again") String key) { }
