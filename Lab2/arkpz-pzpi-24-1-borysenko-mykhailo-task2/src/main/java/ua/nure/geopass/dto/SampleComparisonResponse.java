package ua.nure.geopass.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SampleComparisonResponse(SampleMetrics first, SampleMetrics second,
        BigDecimal massDifferenceG, BigDecimal moistureDifferencePct,
        BigDecimal temperatureDifferenceC, BigDecimal humidityDifferencePct) {
    public record SampleMetrics(UUID sampleId, BigDecimal latestMassG, Instant measuredAt,
            BigDecimal latestMoisturePct, BigDecimal latestTemperatureC,
            BigDecimal latestHumidityPct, long storageViolationSeconds) { }
}


