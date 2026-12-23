package ua.nure.geopass.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Deterministic episode calculation over measurements sorted by event time. */
public final class StorageViolationCalculator {
    private StorageViolationCalculator() { }

    public record Observation(Instant measuredAt, BigDecimal value) { }
    public record Episode(Instant startedAt, Instant endedAt, long durationSeconds,
            BigDecimal minimumValue, BigDecimal maximumValue, boolean ongoing) { }

    public static List<Episode> episodes(List<Observation> observations, BigDecimal minimum,
            BigDecimal maximum, Duration threshold) {
        if (minimum == null && maximum == null) {
            return List.of();
        }
        if (threshold == null || threshold.isNegative() || threshold.isZero()) {
            throw new IllegalArgumentException("Violation duration must be positive");
        }
        List<Episode> result = new ArrayList<>();
        Instant startedAt = null;
        Instant lastOutsideAt = null;
        BigDecimal low = null;
        BigDecimal high = null;
        for (Observation observation : observations.stream()
                .sorted(Comparator.comparing(Observation::measuredAt)).toList()) {
            BigDecimal value = observation.value();
            boolean outside = value != null && ((minimum != null && value.compareTo(minimum) < 0)
                    || (maximum != null && value.compareTo(maximum) > 0));
            if (outside) {
                if (startedAt == null) {
                    startedAt = observation.measuredAt();
                    low = value;
                    high = value;
                } else {
                    low = low.min(value);
                    high = high.max(value);
                }
                lastOutsideAt = observation.measuredAt();
            } else if (startedAt != null) {
                addIfLongEnough(result, startedAt, observation.measuredAt(), low, high, threshold, false);
                startedAt = null;
                lastOutsideAt = null;
                low = null;
                high = null;
            }
        }
        if (startedAt != null) {
            addIfLongEnough(result, startedAt, lastOutsideAt, low, high, threshold, true);
        }
        return List.copyOf(result);
    }

    private static void addIfLongEnough(List<Episode> result, Instant start, Instant end,
            BigDecimal low, BigDecimal high, Duration threshold, boolean ongoing) {
        Duration duration = Duration.between(start, end);
        if (!duration.isNegative() && duration.compareTo(threshold) > 0) {
            result.add(new Episode(start, ongoing ? null : end, duration.getSeconds(), low, high, ongoing));
        }
    }
}

