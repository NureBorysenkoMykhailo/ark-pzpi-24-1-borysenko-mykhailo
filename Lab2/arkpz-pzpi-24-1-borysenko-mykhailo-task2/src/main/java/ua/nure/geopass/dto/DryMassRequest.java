package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record DryMassRequest(
        @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal wetMassG,
        @NotNull @DecimalMin("0") @DecimalMax("100")
        @Schema(description = "Moisture percentage by wet mass") BigDecimal moisturePct) { }

