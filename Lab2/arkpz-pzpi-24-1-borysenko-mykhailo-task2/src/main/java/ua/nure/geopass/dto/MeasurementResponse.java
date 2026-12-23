package ua.nure.geopass.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ua.nure.geopass.domain.*;

/** Stored measurement. */
public record MeasurementResponse(UUID id, BigDecimal massG,
        BigDecimal temperatureC, BigDecimal humidityPct, Instant measuredAt) {
    public static MeasurementResponse from(Measurement m) {
        return new MeasurementResponse(m.getId(), m.getMassG(), m.getTemperatureC(),
                m.getHumidityPct(), m.getMeasuredAt());
    }
}
