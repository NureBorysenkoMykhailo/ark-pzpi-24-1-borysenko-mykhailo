package ua.nure.geopass.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua.nure.geopass.dto.AdministrationDtos.*;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.*;

@ExtendWith(MockitoExtension.class)
class DataArchiveServiceTest {
    @Mock EntityManager entityManager;
    @Mock AppUserRepository users;
    @Mock OriginPlaceRepository places;
    @Mock SampleTypeRepository types;
    @Mock BatchRepository batches;
    @Mock SampleRepository samples;
    @Mock SampleOperationRepository operations;
    @Mock DeviceRepository devices;
    @Mock MeasurementRepository measurements;
    @Mock MoistureRecordRepository moistureRecords;
    @Mock BatchBalanceReviewRepository reviews;
    @Mock StorageViolationRepository violations;
    @Mock ManagedCertificateRepository certificates;
    @Mock SystemSettingRepository settings;
    @Mock AuditLogRepository auditLogs;
    @Mock DataBackupRepository backups;

    @Test
    void invalidReferencesFailBeforeAnyDestructiveDelete() {
        var invalidBatch = new BatchSnapshot(UUID.randomUUID(), "B-1", UUID.randomUUID(),
                new java.math.BigDecimal("10"), new java.math.BigDecimal("0.01"),
                java.time.LocalDate.parse("2026-12-01"));
        DataArchive archive = archive(List.of(invalidBatch));

        assertThrows(ApiException.class, () -> service().restore(archive, UUID.randomUUID()));
        verify(measurements, never()).deleteAllInBatch();
        verify(samples, never()).deleteAllInBatch();
    }

    @Test
    void importRequiresExplicitConfirmationBeforeParsing() {
        assertThrows(ApiException.class, () -> service().importJson("not-json", false, UUID.randomUUID()));
        assertThrows(ApiException.class, () -> service().importCsv("not-csv", false, UUID.randomUUID()));
        verify(samples, never()).deleteAllInBatch();
    }

    private DataArchiveService service() {
        return new DataArchiveService(new ObjectMapper(), entityManager, users, places, types, batches,
                samples, operations, devices, measurements, moistureRecords, reviews, violations,
                certificates, settings, auditLogs, backups);
    }

    private static DataArchive archive(List<BatchSnapshot> batches) {
        return new DataArchive(1, Instant.now(), List.of(), List.of(), List.of(), batches, List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                Map.of("default_loss_tolerance", "0.0100", "storage_violation_duration", "PT1H"));
    }
}

