package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import ua.nure.geopass.domain.*;

/** Credentials for signing in. */
public record LoginRequest(@Schema(example = "admin@geopass.local") @NotBlank String email,
        @NotBlank String password) { }
