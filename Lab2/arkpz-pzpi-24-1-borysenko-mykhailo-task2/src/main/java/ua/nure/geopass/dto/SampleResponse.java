package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;
import ua.nure.geopass.domain.*;

/** Sample passport. */
public record SampleResponse(UUID id, String code, String name, UUID batchId,
        UUID sampleTypeId, SampleState state,
        @Schema(description = "Code of the NFC tag or QR code") String tagCode,
        String description, long version, Instant createdAt) {
    public static SampleResponse from(Sample s) {
        return new SampleResponse(s.getId(), s.getCode(), s.getName(), s.getBatch().getId(),
                s.getSampleType().getId(), s.getState(), s.getTagCode(), s.getDescription(),
                s.getVersion(), s.getCreatedAt());
    }
}
