package ua.nure.geopass.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ua.nure.geopass.domain.Measurement;
import ua.nure.geopass.dto.MeasurementAggregateResponse;

/** Pure service-layer aggregation by sample, batch, and UTC calendar day. */
public final class MeasurementAggregateCalculator {
    private MeasurementAggregateCalculator() { }

    public static List<MeasurementAggregateResponse> aggregate(List<Measurement> readings) {
        Map<Key, Accumulator> grouped = new LinkedHashMap<>();
        for (Measurement reading : readings) {
            UUID sampleId = reading.getSample().getId();
            UUID batchId = reading.getSample().getBatch().getId();
            LocalDate day = reading.getMeasuredAt().atZone(ZoneOffset.UTC).toLocalDate();
            grouped.computeIfAbsent(new Key(sampleId, batchId, day), ignored -> new Accumulator())
                    .add(reading);
            grouped.computeIfAbsent(new Key(null, batchId, day), ignored -> new Accumulator())
                    .add(reading);
        }
        return grouped.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Key::day)
                        .thenComparing(Key::batchId)
                        .thenComparing(Key::sampleId, Comparator.nullsFirst(Comparator.naturalOrder()))))
                .map(entry -> entry.getValue().response(entry.getKey())).toList();
    }

    private record Key(UUID sampleId, UUID batchId, LocalDate day) { }

    private static final class Accumulator {
        private long count;
        private BigDecimal massMin;
        private BigDecimal massMax;
        private BigDecimal massSum = BigDecimal.ZERO;
        private long temperatureCount;
        private BigDecimal temperatureMin;
        private BigDecimal temperatureMax;
        private BigDecimal temperatureSum = BigDecimal.ZERO;
        private long humidityCount;
        private BigDecimal humidityMin;
        private BigDecimal humidityMax;
        private BigDecimal humiditySum = BigDecimal.ZERO;

        private void add(Measurement measurement) {
            BigDecimal mass = measurement.getMassG();
            count++;
            massMin = min(massMin, mass);
            massMax = max(massMax, mass);
            massSum = massSum.add(mass);
            BigDecimal temperature = measurement.getTemperatureC();
            if (temperature != null) {
                temperatureCount++;
                temperatureMin = min(temperatureMin, temperature);
                temperatureMax = max(temperatureMax, temperature);
                temperatureSum = temperatureSum.add(temperature);
            }
            BigDecimal humidity = measurement.getHumidityPct();
            if (humidity != null) {
                humidityCount++;
                humidityMin = min(humidityMin, humidity);
                humidityMax = max(humidityMax, humidity);
                humiditySum = humiditySum.add(humidity);
            }
        }

        private MeasurementAggregateResponse response(Key key) {
            return new MeasurementAggregateResponse(key.sampleId(), key.batchId(), key.day(), count,
                    massMin, massMax, average(massSum, count), temperatureMin, temperatureMax,
                    average(temperatureSum, temperatureCount), humidityMin, humidityMax,
                    average(humiditySum, humidityCount));
        }

        private static BigDecimal min(BigDecimal existing, BigDecimal value) {
            return existing == null || value.compareTo(existing) < 0 ? value : existing;
        }

        private static BigDecimal max(BigDecimal existing, BigDecimal value) {
            return existing == null || value.compareTo(existing) > 0 ? value : existing;
        }

        private static BigDecimal average(BigDecimal sum, long count) {
            return count == 0 ? null : sum.divide(BigDecimal.valueOf(count), 4, RoundingMode.HALF_UP);
        }
    }
}

