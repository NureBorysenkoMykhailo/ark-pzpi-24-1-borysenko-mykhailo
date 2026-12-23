package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import ua.nure.geopass.domain.*;

/** Identifier of the tag to attach to a sample. */
public record TagRequest(@Schema(example = "04A1B2C3") @NotBlank @Size(max = 64) String tagCode) { }
