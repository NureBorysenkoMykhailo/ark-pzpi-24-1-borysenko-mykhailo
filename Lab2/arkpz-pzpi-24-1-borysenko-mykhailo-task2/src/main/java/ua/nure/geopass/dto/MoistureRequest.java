package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Schema(description = "Wet and dry mass recorded by a curator, in grams")
public record MoistureRequest(@NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal wetMassG,
        @NotNull @DecimalMin("0") BigDecimal dryMassG) { }

