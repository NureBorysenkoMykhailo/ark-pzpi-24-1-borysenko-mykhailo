package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.util.UUID;
import ua.nure.geopass.domain.*;

/** Data for registering a new sample. */
public record SampleRequest(@Schema(example = "S-001") @NotBlank @Size(max = 40) String code,
        @Schema(example = "Kaolin clay") @NotBlank @Size(max = 200) String name,
        @NotNull UUID batchId, @NotNull UUID sampleTypeId,
        @Size(max = 4000) String description) { }
