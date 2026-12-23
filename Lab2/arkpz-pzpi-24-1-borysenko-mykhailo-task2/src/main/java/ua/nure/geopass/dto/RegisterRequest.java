package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import ua.nure.geopass.domain.*;

/** Data for self-registration; the new account gets the VIEWER role. */
public record RegisterRequest(
        @Schema(example = "student@nure.ua") @NotBlank @Email String email,
        @Schema(description = "At least 10 characters", example = "correct-horse-battery")
        @NotBlank @Size(min = 10, max = 128) String password,
        @Schema(example = "Mykhailo") @NotBlank @Size(max = 100) String displayName) { }
