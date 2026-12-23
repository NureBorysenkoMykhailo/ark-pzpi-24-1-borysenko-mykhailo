package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.Instant;
import ua.nure.geopass.domain.*;

/** Access token returned after a successful sign-in. */
public record TokenResponse(
        @Schema(description = "JWT to send as: Authorization: Bearer <token>") String accessToken,
        @Schema(description = "Moment when the token expires (UTC)") Instant expiresAt) { }
