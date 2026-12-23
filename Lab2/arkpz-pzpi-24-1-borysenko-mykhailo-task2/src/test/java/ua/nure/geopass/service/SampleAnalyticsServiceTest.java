package ua.nure.geopass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua.nure.geopass.domain.Measurement;
import ua.nure.geopass.domain.MoistureRecord;
import ua.nure.geopass.domain.StorageViolation;
import ua.nure.geopass.repository.MeasurementRepository;
import ua.nure.geopass.repository.MoistureRecordRepository;
import ua.nure.geopass.repository.SampleRepository;
import ua.nure.geopass.repository.StorageViolationRepository;

@ExtendWith(MockitoExtension.class)
class SampleAnalyticsServiceTest {
    @Mock SampleRepository samples;
    @Mock MeasurementRepository measurements;
    @Mock MoistureRecordRepository moistureRecords;
    @Mock StorageViolationRepository violations;

    @Test
    void comparisonUsesLatestReadingsMoistureAndViolationDurations() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        when(samples.existsById(firstId)).thenReturn(true);
        when(samples.existsById(secondId)).thenReturn(true);
        when(measurements.findFirstBySampleIdOrderByMeasuredAtDescIdDesc(firstId))
                .thenReturn(Optional.of(measurement("250", "20", "40")));
        when(measurements.findFirstBySampleIdOrderByMeasuredAtDescIdDesc(secondId))
                .thenReturn(Optional.of(measurement("200", "15", "50")));
        when(moistureRecords.findBySampleIdOrderByRecordedAtDesc(firstId))
                .thenReturn(List.of(moisture("10")));
        when(moistureRecords.findBySampleIdOrderByRecordedAtDesc(secondId))
                .thenReturn(List.of(moisture("5")));
        when(violations.findBySampleIdOrderByStartedAtDesc(firstId))
                .thenReturn(List.of(violation(60), violation(30)));
        when(violations.findBySampleIdOrderByStartedAtDesc(secondId))
                .thenReturn(List.of(violation(20)));

        var result = new SampleAnalyticsService(samples, measurements, moistureRecords, violations)
                .compare(firstId, secondId);

        assertEquals(new BigDecimal("50"), result.massDifferenceG());
        assertEquals(new BigDecimal("5"), result.moistureDifferencePct());
        assertEquals(new BigDecimal("5"), result.temperatureDifferenceC());
        assertEquals(new BigDecimal("10"), result.humidityDifferencePct());
        assertEquals(90, result.first().storageViolationSeconds());
        assertEquals(20, result.second().storageViolationSeconds());
    }

    private static Measurement measurement(String mass, String temperature, String humidity) {
        var measurement = new Measurement();
        measurement.setMassG(new BigDecimal(mass));
        measurement.setTemperatureC(new BigDecimal(temperature));
        measurement.setHumidityPct(new BigDecimal(humidity));
        measurement.setMeasuredAt(Instant.parse("2026-12-01T10:00:00Z"));
        return measurement;
    }

    private static MoistureRecord moisture(String percent) {
        var record = new MoistureRecord();
        record.setMoisturePct(new BigDecimal(percent));
        return record;
    }

    private static StorageViolation violation(long seconds) {
        var event = new StorageViolation();
        event.setDurationSeconds(seconds);
        return event;
    }
}

