package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import ua.nure.geopass.domain.*;

/** Data for registering a device. */
public record DeviceRequest(@Schema(example = "ST-001") @NotBlank @Size(max = 64) String serial,
        @Schema(example = "Weighing station") @NotBlank @Size(max = 100) String name) { }
