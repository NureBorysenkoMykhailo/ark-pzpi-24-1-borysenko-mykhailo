package ua.nure.geopass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ua.nure.geopass.domain.Batch;
import ua.nure.geopass.domain.Measurement;
import ua.nure.geopass.domain.Sample;

class MeasurementAggregateCalculatorTest {
    private final UUID batchId = UUID.randomUUID();
    private final UUID sampleA = UUID.randomUUID();
    private final UUID sampleB = UUID.randomUUID();

    @Test
    void calculatesSampleAndBatchDailyCountMinMaxAndAverage() {
        var a1 = reading(sampleA, "2026-12-01T10:00:00Z", "10", "20", "40");
        var a2 = reading(sampleA, "2026-12-01T11:00:00Z", "30", null, null);
        var b1 = reading(sampleB, "2026-12-01T12:00:00Z", "20", "10", "60");

        var rows = MeasurementAggregateCalculator.aggregate(List.of(a1, a2, b1));
        var sampleRow = rows.stream().filter(r -> sampleA.equals(r.sampleId())).findFirst().orElseThrow();
        var batchRow = rows.stream().filter(r -> r.sampleId() == null).findFirst().orElseThrow();

        assertEquals(2, sampleRow.count());
        assertEquals(new BigDecimal("10"), sampleRow.massMinG());
        assertEquals(new BigDecimal("30"), sampleRow.massMaxG());
        assertEquals(new BigDecimal("20.0000"), sampleRow.massAverageG());
        assertEquals(new BigDecimal("20"), sampleRow.temperatureMinC());
        assertEquals(new BigDecimal("20.0000"), sampleRow.temperatureAverageC());
        assertEquals(new BigDecimal("40.0000"), sampleRow.humidityAveragePct());

        assertEquals(3, batchRow.count());
        assertEquals(new BigDecimal("10"), batchRow.massMinG());
        assertEquals(new BigDecimal("30"), batchRow.massMaxG());
        assertEquals(new BigDecimal("20.0000"), batchRow.massAverageG());
        assertEquals(new BigDecimal("15.0000"), batchRow.temperatureAverageC());
        assertEquals(new BigDecimal("50.0000"), batchRow.humidityAveragePct());
    }

    @Test
    void groupsDaysInUtcAndKeepsDifferentBatchesSeparate() {
        var beforeUtcMidnight = reading(sampleA, "2026-12-01T23:30:00Z", "1", null, null);
        var afterUtcMidnight = reading(sampleA, "2026-12-02T00:30:00Z", "2", null, null);
        var rows = MeasurementAggregateCalculator.aggregate(List.of(beforeUtcMidnight, afterUtcMidnight));
        assertEquals(4, rows.size());
        assertEquals(2, rows.stream().map(ua.nure.geopass.dto.MeasurementAggregateResponse::day).distinct().count());
        var dayTwo = rows.stream().filter(r -> sampleA.equals(r.sampleId()))
                .filter(r -> r.day().toString().equals("2026-12-02")).findFirst().orElseThrow();
        assertNull(dayTwo.temperatureAverageC());
    }

    private Measurement reading(UUID sampleId, String at, String mass, String temperature, String humidity) {
        var batch = new Batch();
        batch.setId(batchId);
        var sample = new Sample();
        sample.setId(sampleId);
        sample.setBatch(batch);
        var measurement = new Measurement();
        measurement.setSample(sample);
        measurement.setMeasuredAt(Instant.parse(at));
        measurement.setMassG(new BigDecimal(mass));
        measurement.setTemperatureC(temperature == null ? null : new BigDecimal(temperature));
        measurement.setHumidityPct(humidity == null ? null : new BigDecimal(humidity));
        return measurement;
    }
}

