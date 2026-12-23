package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.util.UUID;
import ua.nure.geopass.domain.*;

/** Place where samples were collected. */
public record PlaceDto(@Schema(accessMode = Schema.AccessMode.READ_ONLY) UUID id,
        @Schema(example = "Training quarry") @NotBlank @Size(max = 200) String name,
        @Schema(example = "49.99") @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @Schema(example = "36.23") @DecimalMin("-180") @DecimalMax("180") Double longitude) {
    public static PlaceDto from(OriginPlace p) {
        return new PlaceDto(p.getId(), p.getName(), p.getLatitude(), p.getLongitude());
    }
}
