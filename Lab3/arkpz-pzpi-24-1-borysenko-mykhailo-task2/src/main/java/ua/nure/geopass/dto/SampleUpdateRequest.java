package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import ua.nure.geopass.domain.*;

/** Data for editing a sample passport. */
public record SampleUpdateRequest(@NotBlank @Size(max = 200) String name,
        @Size(max = 4000) String description,
        @Schema(description = "Version the client has edited; a mismatch gives 409") @NotNull Long version) { }
