package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;
import ua.nure.geopass.domain.*;

/** Sample type with the allowed storage conditions. */
public record SampleTypeDto(@Schema(accessMode = Schema.AccessMode.READ_ONLY) UUID id,
        @Schema(example = "Clay rocks") @NotBlank @Size(max = 100) String name,
        @Schema(description = "Degrees Celsius", example = "10") BigDecimal minTemperature,
        @Schema(description = "Degrees Celsius", example = "25") BigDecimal maxTemperature,
        @Schema(description = "Relative humidity, %", example = "30") BigDecimal minHumidity,
        @Schema(description = "Relative humidity, %", example = "60") BigDecimal maxHumidity) {
    public static SampleTypeDto from(SampleType t) {
        return new SampleTypeDto(t.getId(), t.getName(), t.getMinTemperature(),
                t.getMaxTemperature(), t.getMinHumidity(), t.getMaxHumidity());
    }
}
