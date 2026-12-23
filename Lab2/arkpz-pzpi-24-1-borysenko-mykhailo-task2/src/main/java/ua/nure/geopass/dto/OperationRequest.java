package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import ua.nure.geopass.domain.*;

/** Manual operation on a sample; only STORE and WRITE_OFF are accepted. */
public record OperationRequest(@NotNull OperationType type,
        @Schema(example = "Cabinet 2") @Size(max = 500) String note) { }
