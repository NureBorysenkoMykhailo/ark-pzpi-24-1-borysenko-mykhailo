package ua.nure.geopass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class StorageViolationCalculatorTest {
    private static final Instant T0 = Instant.parse("2026-12-01T00:00:00Z");
    private static final BigDecimal MIN = new BigDecimal("10");
    private static final BigDecimal MAX = new BigDecimal("20");
    private static final Duration THRESHOLD = Duration.ofHours(1);

    @Test
    void sortsOutOfOrderObservationsAndCreatesOneEpisodeAfterThreshold() {
        var episodes = StorageViolationCalculator.episodes(List.of(
                obs(3601, "15"), obs(1800, "8"), obs(0, "7")), MIN, MAX, THRESHOLD);
        assertEquals(1, episodes.size());
        assertEquals(T0, episodes.getFirst().startedAt());
        assertEquals(T0.plusSeconds(3601), episodes.getFirst().endedAt());
        assertEquals(3601, episodes.getFirst().durationSeconds());
        assertFalse(episodes.getFirst().ongoing());
        assertEquals(new BigDecimal("7"), episodes.getFirst().minimumValue());
        assertEquals(new BigDecimal("8"), episodes.getFirst().maximumValue());
    }

    @Test
    void shorterEpisodeIsNotReportedAndInRangeReadingClosesEpisode() {
        var episodes = StorageViolationCalculator.episodes(List.of(
                obs(0, "5"), obs(1800, "5"), obs(3599, "15")), MIN, MAX, THRESHOLD);
        assertTrue(episodes.isEmpty());
    }

    @Test
    void ongoingEpisodeUsesLatestOutOfRangeInstantOnceDurationExceedsThreshold() {
        var episodes = StorageViolationCalculator.episodes(List.of(
                obs(0, "25"), obs(3601, "22")), MIN, MAX, THRESHOLD);
        assertEquals(1, episodes.size());
        assertNull(episodes.getFirst().endedAt());
        assertTrue(episodes.getFirst().ongoing());
    }

    @Test
    void exactConfiguredDurationIsNotLongerThanThreshold() {
        assertTrue(StorageViolationCalculator.episodes(List.of(obs(0, "25"), obs(3600, "25")),
                MIN, MAX, THRESHOLD).isEmpty());
    }

    @Test
    void missingSensorLimitsDisableDimensionAndMissingValuesBreakContinuity() {
        assertTrue(StorageViolationCalculator.episodes(List.of(obs(0, "30"), obs(3600, "30")),
                null, null, THRESHOLD).isEmpty());
        assertTrue(StorageViolationCalculator.episodes(List.of(obs(0, "30"), obs(3599, null),
                obs(7200, "30")), MIN, MAX, THRESHOLD).isEmpty());
    }

    private static StorageViolationCalculator.Observation obs(long seconds, String value) {
        return new StorageViolationCalculator.Observation(T0.plusSeconds(seconds),
                value == null ? null : new BigDecimal(value));
    }
}

