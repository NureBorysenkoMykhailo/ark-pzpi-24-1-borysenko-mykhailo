package ua.nure.geopass.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MeasurementAggregateResponse(UUID sampleId, UUID batchId, LocalDate day,
        long count, BigDecimal massMinG, BigDecimal massMaxG, BigDecimal massAverageG,
        BigDecimal temperatureMinC, BigDecimal temperatureMaxC, BigDecimal temperatureAverageC,
        BigDecimal humidityMinPct, BigDecimal humidityMaxPct, BigDecimal humidityAveragePct) { }

