package ua.nure.geopass.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.domain.StorageViolation;
import ua.nure.geopass.repository.MeasurementRepository;
import ua.nure.geopass.repository.StorageViolationRepository;

/** Rebuilds event-time episodes so late/out-of-order packets correct existing intervals. */
@Service
@Transactional
public class StorageViolationService {
    private final MeasurementRepository measurements;
    private final StorageViolationRepository violations;
    private final SystemSettingsService settings;
    private final Duration minimumDuration;

    public StorageViolationService(MeasurementRepository measurements,
            StorageViolationRepository violations, SystemSettingsService settings,
            @Value("${geopass.storage.violation-duration:PT1H}") Duration minimumDuration) {
        this.measurements = measurements;
        this.violations = violations;
        if (minimumDuration == null || minimumDuration.compareTo(Duration.ofSeconds(1)) < 0) {
            throw new IllegalStateException("geopass.storage.violation-duration must be positive");
        }
        this.settings = settings;
        this.minimumDuration = minimumDuration;
    }

    public void recompute(UUID sampleId) {
        var sample = measurements.findFirstBySampleIdOrderByMeasuredAtDescIdDesc(sampleId)
                .map(ua.nure.geopass.domain.Measurement::getSample).orElse(null);
        if (sample == null) {
            return;
        }
        Duration duration = settings.violationDuration(minimumDuration);
        var readings = measurements.findBySampleIdOrderByMeasuredAtAscIdAsc(sampleId);
        Map<UUID, StorageViolation> calculated = new HashMap<>();
        append(calculated, sample, StorageViolation.Dimension.TEMPERATURE,
                readings.stream().map(m -> new StorageViolationCalculator.Observation(
                        m.getMeasuredAt(), m.getTemperatureC())).toList(),
                sample.getSampleType().getMinTemperature(), sample.getSampleType().getMaxTemperature(), duration);
        append(calculated, sample, StorageViolation.Dimension.HUMIDITY,
                readings.stream().map(m -> new StorageViolationCalculator.Observation(
                        m.getMeasuredAt(), m.getHumidityPct())).toList(),
                sample.getSampleType().getMinHumidity(), sample.getSampleType().getMaxHumidity(), duration);

        List<StorageViolation> existing = violations.findBySampleIdOrderByStartedAtDesc(sampleId);
        Map<UUID, StorageViolation> existingById = new HashMap<>();
        existing.forEach(event -> existingById.put(event.getId(), event));
        List<StorageViolation> desired = new ArrayList<>();
        calculated.values().forEach(event -> {
            StorageViolation current = existingById.remove(event.getId());
            if (current != null) {
                current.setEndedAt(event.getEndedAt());
                current.setDurationSeconds(event.getDurationSeconds());
                current.setMinimumValue(event.getMinimumValue());
                current.setMaximumValue(event.getMaximumValue());
                desired.add(current);
            } else {
                desired.add(event);
            }
        });
        if (!existingById.isEmpty()) {
            violations.deleteAll(existingById.values());
        }
        violations.saveAll(desired);
    }

    private void append(Map<UUID, StorageViolation> target, ua.nure.geopass.domain.Sample sample,
            StorageViolation.Dimension dimension, List<StorageViolationCalculator.Observation> readings,
            java.math.BigDecimal minimum, java.math.BigDecimal maximum, Duration duration) {
        UUID sampleId = sample.getId();
        for (var episode : StorageViolationCalculator.episodes(readings, minimum, maximum, duration)) {
            UUID id = UUID.nameUUIDFromBytes((sampleId + ":" + dimension + ":" + episode.startedAt())
                    .getBytes(StandardCharsets.UTF_8));
            var event = new StorageViolation();
            event.setId(id);
            event.setSample(sample);
            event.setDimension(dimension);
            event.setStartedAt(episode.startedAt());
            event.setEndedAt(episode.endedAt());
            event.setDurationSeconds(episode.durationSeconds());
            event.setMinimumValue(episode.minimumValue());
            event.setMaximumValue(episode.maximumValue());
            event.setCreatedAt(Instant.now());
            target.put(id, event);
        }
    }
}

