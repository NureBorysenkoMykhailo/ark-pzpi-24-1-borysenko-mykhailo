package ua.nure.geopass.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ua.nure.geopass.domain.StorageViolation;

public record StorageViolationResponse(UUID id, UUID sampleId,
        StorageViolation.Dimension dimension, Instant startedAt, Instant endedAt,
        long durationSeconds, boolean ongoing, BigDecimal minimumValue, BigDecimal maximumValue) {
    public static StorageViolationResponse from(StorageViolation event) {
        return new StorageViolationResponse(event.getId(), event.getSample().getId(),
                event.getDimension(), event.getStartedAt(), event.getEndedAt(),
                event.getDurationSeconds(), event.getEndedAt() == null,
                event.getMinimumValue(), event.getMaximumValue());
    }
}

