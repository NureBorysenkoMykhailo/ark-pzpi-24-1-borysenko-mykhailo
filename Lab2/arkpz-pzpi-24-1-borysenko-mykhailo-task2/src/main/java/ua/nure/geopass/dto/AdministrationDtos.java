package ua.nure.geopass.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ua.nure.geopass.domain.*;

public final class AdministrationDtos {
    private AdministrationDtos() { }

    public record SystemSettingsResponse(BigDecimal defaultLossTolerance,
            String storageViolationDuration, UUID updatedBy, Instant updatedAt) { }

    public record SystemSettingsRequest(
            @DecimalMin("0") @DecimalMax("1") BigDecimal defaultLossTolerance,
            @Size(max = 64) String storageViolationDuration) { }

    public record AuditLogResponse(UUID id, UUID actorId, String actorRole, String action,
            String resourcePath, int httpStatus, String requestId, Instant occurredAt) {
        public static AuditLogResponse from(AuditLog row) {
            return new AuditLogResponse(row.getId(), row.getActorId(), row.getActorRole(),
                    row.getAction(), row.getResourcePath(), row.getHttpStatus(),
                    row.getRequestId(), row.getOccurredAt());
        }
    }

    public record CertificateRegistrationRequest(
            @NotNull ManagedCertificate.CertificateType type,
            @NotBlank @Size(max = 65536) String certificatePem) { }

    public record CertificateResponse(UUID id, ManagedCertificate.CertificateType type,
            String subject, String serialNumber, String fingerprintSha256,
            Instant validFrom, Instant expiresAt, Instant registeredAt, Instant revokedAt,
            boolean revoked) {
        public static CertificateResponse from(ManagedCertificate cert) {
            return new CertificateResponse(cert.getId(), cert.getCertificateType(), cert.getSubject(),
                    cert.getSerialNumber(), cert.getFingerprintSha256(), cert.getValidFrom(),
                    cert.getExpiresAt(), cert.getRegisteredAt(), cert.getRevokedAt(), cert.getRevokedAt() != null);
        }
    }

    public record RestoreConfirmation(@AssertTrue boolean confirmed) { }

    @Schema(description = "Versioned data archive. Password hashes and device keys are intentionally excluded.")
    public record DataArchive(int version, Instant exportedAt, List<UserSnapshot> users,
            List<PlaceSnapshot> originPlaces, List<TypeSnapshot> sampleTypes,
            List<BatchSnapshot> batches, List<SampleSnapshot> samples,
            List<OperationSnapshot> operations, List<DeviceSnapshot> devices,
            List<MeasurementSnapshot> measurements, List<MoistureSnapshot> moistureRecords,
            List<BatchReviewSnapshot> batchReviews, List<ViolationSnapshot> storageViolations,
            List<CertificateSnapshot> certificates, List<AuditSnapshot> auditLogs,
            Map<String, String> settings) { }

    public record UserSnapshot(UUID id, String email, String displayName, Role role) { }
    public record PlaceSnapshot(UUID id, String name, Double latitude, Double longitude) { }
    public record TypeSnapshot(UUID id, String name, BigDecimal minTemperature,
            BigDecimal maxTemperature, BigDecimal minHumidity, BigDecimal maxHumidity) { }
    public record BatchSnapshot(UUID id, String code, UUID originPlaceId, BigDecimal initialMassG,
            BigDecimal lossTolerance, LocalDate collectedOn) { }
    public record SampleSnapshot(UUID id, String code, String name, UUID batchId, UUID sampleTypeId,
            SampleState state, String tagCode, String description, long version, Instant createdAt) { }
    public record OperationSnapshot(UUID id, UUID sampleId, UUID userId,
            OperationType type, String note, Instant performedAt) { }
    public record DeviceSnapshot(UUID id, String serial, String name, boolean active) { }
    public record MeasurementSnapshot(UUID id, UUID packetId, UUID deviceId, UUID sampleId,
            BigDecimal massG, BigDecimal temperatureC, BigDecimal humidityPct,
            Instant measuredAt, Instant receivedAt) { }
    public record MoistureSnapshot(UUID id, UUID sampleId, BigDecimal wetMassG, BigDecimal dryMassG,
            BigDecimal moisturePct, UUID recordedBy, Instant recordedAt) { }
    public record BatchReviewSnapshot(UUID id, UUID batchId, String explanation,
            UUID recordedBy, Instant recordedAt) { }
    public record ViolationSnapshot(UUID id, UUID sampleId, StorageViolation.Dimension dimension,
            Instant startedAt, Instant endedAt, long durationSeconds, BigDecimal minimumValue,
            BigDecimal maximumValue, Instant createdAt) { }
    public record CertificateSnapshot(UUID id, ManagedCertificate.CertificateType type,
            String subject, String serialNumber, String fingerprintSha256, String certificatePem,
            Instant validFrom, Instant expiresAt, UUID registeredBy, Instant registeredAt, Instant revokedAt) { }
    public record AuditSnapshot(UUID id, UUID actorId, String actorRole, String action,
            String resourcePath, int httpStatus, String requestId, Instant occurredAt) { }
}

