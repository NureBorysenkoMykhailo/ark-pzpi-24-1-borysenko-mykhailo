package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ua.nure.geopass.domain.*;

/** Packet of measurements sent by a device. */
public record MeasurementRequest(
        @Schema(description = "Unique packet id; resending the same id creates no duplicate")
        @NotNull UUID packetId,
        @Schema(example = "04A1B2C3") @NotBlank String tagCode,
        @Schema(description = "Mass, grams", example = "245.30") @NotNull @PositiveOrZero BigDecimal massG,
        @Schema(description = "Air temperature, Celsius", example = "21.5") BigDecimal temperatureC,
        @Schema(description = "Relative humidity, %", example = "44")
        @DecimalMin("0") @DecimalMax("100") BigDecimal humidityPct,
        @Schema(description = "Moment of measurement (UTC)") @NotNull Instant measuredAt) { }
