package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import ua.nure.geopass.domain.*;

/** Batch of material that is divided into samples. */
public record BatchDto(@Schema(accessMode = Schema.AccessMode.READ_ONLY) UUID id,
        @Schema(example = "B-001") @NotBlank @Size(max = 40) String code,
        @NotNull UUID originPlaceId,
        @Schema(description = "Initial mass, grams", example = "1000") @NotNull @Positive BigDecimal initialMassG,
        @Schema(description = "Allowed relative loss, 0..1; defaults to the ADMIN setting", example = "0.01")
        @DecimalMin("0") @DecimalMax("1") BigDecimal lossTolerance,
        @Schema(example = "2026-12-01") @NotNull @PastOrPresent LocalDate collectedOn) {
    public static BatchDto from(Batch b) {
        return new BatchDto(b.getId(), b.getCode(), b.getOriginPlace().getId(),
                b.getInitialMassG(), b.getLossTolerance(), b.getCollectedOn());
    }
}
