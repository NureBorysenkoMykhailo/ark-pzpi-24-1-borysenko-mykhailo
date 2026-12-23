package ua.nure.geopass.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.domain.*;
import ua.nure.geopass.dto.AdministrationDtos.*;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.*;

@Service
@RequiredArgsConstructor
@Transactional
public class DataArchiveService {
    private static final int ARCHIVE_VERSION = 1;
    private static final int MAX_ROWS = 100_000;
    private static final int MAX_ARCHIVE_CHARS = 50_000_000;
    private final ObjectMapper objectMapper;
    private final EntityManager entityManager;
    private final AppUserRepository users;
    private final OriginPlaceRepository places;
    private final SampleTypeRepository types;
    private final BatchRepository batches;
    private final SampleRepository samples;
    private final SampleOperationRepository operations;
    private final DeviceRepository devices;
    private final MeasurementRepository measurements;
    private final MoistureRecordRepository moistureRecords;
    private final BatchBalanceReviewRepository reviews;
    private final StorageViolationRepository violations;
    private final ManagedCertificateRepository certificates;
    private final SystemSettingRepository settings;
    private final AuditLogRepository auditLogs;
    private final DataBackupRepository backups;
    private final SecureRandom random = new SecureRandom();

    @Transactional(readOnly = true)
    public DataArchive exportArchive() {
        return new DataArchive(ARCHIVE_VERSION, Instant.now(),
                users.findAll().stream().map(u -> new UserSnapshot(u.getId(), u.getEmail(), u.getDisplayName(), u.getRole())).toList(),
                places.findAll().stream().map(p -> new PlaceSnapshot(p.getId(), p.getName(), p.getLatitude(), p.getLongitude())).toList(),
                types.findAll().stream().map(t -> new TypeSnapshot(t.getId(), t.getName(), t.getMinTemperature(), t.getMaxTemperature(), t.getMinHumidity(), t.getMaxHumidity())).toList(),
                batches.findAll().stream().map(b -> new BatchSnapshot(b.getId(), b.getCode(), b.getOriginPlace().getId(), b.getInitialMassG(), b.getLossTolerance(), b.getCollectedOn())).toList(),
                samples.findAll().stream().map(s -> new SampleSnapshot(s.getId(), s.getCode(), s.getName(), s.getBatch().getId(), s.getSampleType().getId(), s.getState(), s.getTagCode(), s.getDescription(), s.getVersion(), s.getCreatedAt())).toList(),
                operations.findAll().stream().map(o -> new OperationSnapshot(o.getId(), o.getSample().getId(), o.getUser() == null ? null : o.getUser().getId(), o.getType(), o.getNote(), o.getPerformedAt())).toList(),
                devices.findAll().stream().map(d -> new DeviceSnapshot(d.getId(), d.getSerial(), d.getName(), d.isActive())).toList(),
                measurements.findAll().stream().map(m -> new MeasurementSnapshot(m.getId(), m.getPacketId(), m.getDevice().getId(), m.getSample().getId(), m.getMassG(), m.getTemperatureC(), m.getHumidityPct(), m.getMeasuredAt(), m.getReceivedAt())).toList(),
                moistureRecords.findAll().stream().map(m -> new MoistureSnapshot(m.getId(), m.getSample().getId(), m.getWetMassG(), m.getDryMassG(), m.getMoisturePct(), m.getRecordedBy().getId(), m.getRecordedAt())).toList(),
                reviews.findAll().stream().map(r -> new BatchReviewSnapshot(r.getId(), r.getBatch().getId(), r.getExplanation(), r.getRecordedBy().getId(), r.getRecordedAt())).toList(),
                violations.findAll().stream().map(v -> new ViolationSnapshot(v.getId(), v.getSample().getId(), v.getDimension(), v.getStartedAt(), v.getEndedAt(), v.getDurationSeconds(), v.getMinimumValue(), v.getMaximumValue(), v.getCreatedAt())).toList(),
                certificates.findAll().stream().map(c -> new CertificateSnapshot(c.getId(), c.getCertificateType(), c.getSubject(), c.getSerialNumber(), c.getFingerprintSha256(), c.getCertificatePem(), c.getValidFrom(), c.getExpiresAt(), c.getRegisteredBy(), c.getRegisteredAt(), c.getRevokedAt())).toList(),
                auditLogs.findAll().stream().map(a -> new AuditSnapshot(a.getId(), a.getActorId(), a.getActorRole(), a.getAction(), a.getResourcePath(), a.getHttpStatus(), a.getRequestId(), a.getOccurredAt())).toList(),
                settings.findAll().stream().collect(LinkedHashMap::new,
                        (map, row) -> map.put(row.getKey(), row.getValue()), Map::putAll));
    }

    @Transactional(readOnly = true)
    public String exportJson() {
        try {
            return objectMapper.writeValueAsString(exportArchive());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize archive", ex);
        }
    }

    @Transactional(readOnly = true)
    public String exportCsv() {
        DataArchive archive = exportArchive();
        StringBuilder csv = new StringBuilder("section,payload\r\n");
        append(csv, "meta", write(Map.of("version", archive.version(), "exportedAt", archive.exportedAt())));
        rows(csv, "users", archive.users());
        rows(csv, "originPlaces", archive.originPlaces());
        rows(csv, "sampleTypes", archive.sampleTypes());
        rows(csv, "batches", archive.batches());
        rows(csv, "samples", archive.samples());
        rows(csv, "operations", archive.operations());
        rows(csv, "devices", archive.devices());
        rows(csv, "measurements", archive.measurements());
        rows(csv, "moistureRecords", archive.moistureRecords());
        rows(csv, "batchReviews", archive.batchReviews());
        rows(csv, "storageViolations", archive.storageViolations());
        rows(csv, "certificates", archive.certificates());
        rows(csv, "auditLogs", archive.auditLogs());
        append(csv, "settings", write(archive.settings()));
        return csv.toString();
    }

    public RestoreResult importJson(String json, boolean confirmed, UUID actorId) {
        requireConfirmation(confirmed);
        checkArchiveSize(json);
        try {
            return restore(objectMapper.readValue(json, DataArchive.class), actorId);
        } catch (IOException ex) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
    }

    public RestoreResult importCsv(String csv, boolean confirmed, UUID actorId) {
        requireConfirmation(confirmed);
        checkArchiveSize(csv);
        try {
            Map<String, List<String>> sections = parseCsv(csv);
            var meta = objectMapper.readTree(required(sections, "meta"));
            DataArchive archive = new DataArchive(meta.path("version").asInt(),
                    Instant.parse(meta.path("exportedAt").asText()),
                    readRows(sections, "users", UserSnapshot.class),
                    readRows(sections, "originPlaces", PlaceSnapshot.class),
                    readRows(sections, "sampleTypes", TypeSnapshot.class),
                    readRows(sections, "batches", BatchSnapshot.class),
                    readRows(sections, "samples", SampleSnapshot.class),
                    readRows(sections, "operations", OperationSnapshot.class),
                    readRows(sections, "devices", DeviceSnapshot.class),
                    readRows(sections, "measurements", MeasurementSnapshot.class),
                    readRows(sections, "moistureRecords", MoistureSnapshot.class),
                    readRows(sections, "batchReviews", BatchReviewSnapshot.class),
                    readRows(sections, "storageViolations", ViolationSnapshot.class),
                    readRows(sections, "certificates", CertificateSnapshot.class),
                    readRows(sections, "auditLogs", AuditSnapshot.class),
                    objectMapper.readValue(required(sections, "settings"), objectMapper.getTypeFactory()
                            .constructMapType(Map.class, String.class, String.class)));
            return restore(archive, actorId);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
    }

    public RestoreResult restore(DataArchive archive, UUID actorId) {
        validate(archive);
        Map<UUID, Device> existingDevices = new HashMap<>();
        Map<String, Device> existingDevicesBySerial = new HashMap<>();
        devices.findAll().forEach(device -> {
            existingDevices.put(device.getId(), device);
            existingDevicesBySerial.put(device.getSerial(), device);
        });
        int createdDisabledDevices = 0;
        for (DeviceSnapshot snapshot : archive.devices()) {
            Device device = existingDevices.get(snapshot.id());
            if (device != null && !device.getSerial().equals(snapshot.serial())) {
                throw ApiException.conflict("error.archiveConflict");
            }
            Device sameSerial = existingDevicesBySerial.get(snapshot.serial());
            if (device == null && sameSerial != null) {
                throw ApiException.conflict("error.archiveConflict");
            }
        }
        validateUsersAndReferences(archive);
        for (CertificateSnapshot cert : archive.certificates()) {
            validateCertificateSnapshot(cert);
            ManagedCertificate existingById = certificates.findById(cert.id()).orElse(null);
            if (existingById != null && !existingById.getFingerprintSha256().equalsIgnoreCase(cert.fingerprintSha256())) {
                throw ApiException.conflict("error.archiveConflict");
            }
        }

        // The entire replacement is one database transaction; any failure rolls all deletes/inserts back.
        measurements.deleteAllInBatch();
        violations.deleteAllInBatch();
        moistureRecords.deleteAllInBatch();
        reviews.deleteAllInBatch();
        operations.deleteAllInBatch();
        samples.deleteAllInBatch();
        batches.deleteAllInBatch();
        types.deleteAllInBatch();
        places.deleteAllInBatch();
        entityManager.flush();

        for (Device device : existingDevices.values()) {
            device.setActive(false);
        }
        devices.flush();
        for (DeviceSnapshot snapshot : archive.devices()) {
            Device device = existingDevices.get(snapshot.id());
            if (device == null) {
                device = new Device();
                device.setId(snapshot.id());
                device.setSerial(snapshot.serial());
                device.setName(snapshot.name());
                device.setKeyHash(randomKeyHash());
                device.setActive(false);
                devices.save(device);
                createdDisabledDevices++;
            } else {
                device.setName(snapshot.name());
                device.setActive(snapshot.active());
            }
        }
        devices.flush();

        savePlaces(archive); saveTypes(archive); saveBatches(archive); saveSamples(archive);
        saveOperations(archive); saveMeasurements(archive); saveMoisture(archive);
        saveReviews(archive); saveViolations(archive);
        replaceSettings(archive.settings(), actorId);
        restoreCertificates(archive.certificates());
        restoreAuditLogs(archive.auditLogs());
        entityManager.flush();
        return new RestoreResult(archive.samples().size(), archive.measurements().size(), createdDisabledDevices);
    }

    public BackupResponse createBackup(UUID actorId) {
        String archiveJson = exportJson();
        checkArchiveSize(archiveJson);
        try {
            validate(objectMapper.readValue(archiveJson, DataArchive.class));
        } catch (IOException ex) {
            throw new IllegalStateException("Generated backup could not be validated", ex);
        }
        DataBackup backup = new DataBackup();
        backup.setId(UUID.randomUUID());
        backup.setCreatedBy(actorId);
        backup.setCreatedAt(Instant.now());
        backup.setArchiveJson(archiveJson);
        backups.save(backup);
        return new BackupResponse(backup.getId(), backup.getCreatedAt(), backup.getCreatedBy());
    }

    @Transactional(readOnly = true)
    public List<BackupResponse> backups() {
        return backups.findAll(org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC, "createdAt"))
                .stream().map(b -> new BackupResponse(b.getId(), b.getCreatedAt(), b.getCreatedBy())).toList();
    }

    public RestoreResult restoreBackup(UUID backupId, boolean confirmed, UUID actorId) {
        requireConfirmation(confirmed);
        DataBackup backup = backups.findById(backupId).orElseThrow(ApiException::notFound);
        try {
            return restore(objectMapper.readValue(backup.getArchiveJson(), DataArchive.class), actorId);
        } catch (IOException ex) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
    }

    private void validate(DataArchive a) {
        try {
            validateContents(a);
        } catch (ApiException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
    }

    private void validateContents(DataArchive a) {
        if (a == null || a.version() != ARCHIVE_VERSION || a.users() == null || a.originPlaces() == null
                || a.sampleTypes() == null || a.batches() == null || a.samples() == null
                || a.operations() == null || a.devices() == null || a.measurements() == null
                || a.moistureRecords() == null || a.batchReviews() == null || a.storageViolations() == null
                || a.certificates() == null || a.auditLogs() == null || a.settings() == null
                || totalRows(a) > MAX_ROWS) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
        requireUnique(a.users().stream().map(UserSnapshot::id).toList());
        requireUnique(a.originPlaces().stream().map(PlaceSnapshot::id).toList());
        requireUnique(a.sampleTypes().stream().map(TypeSnapshot::id).toList());
        requireUnique(a.batches().stream().map(BatchSnapshot::id).toList());
        requireUnique(a.samples().stream().map(SampleSnapshot::id).toList());
        requireUnique(a.operations().stream().map(OperationSnapshot::id).toList());
        requireUnique(a.devices().stream().map(DeviceSnapshot::id).toList());
        requireUnique(a.measurements().stream().map(MeasurementSnapshot::id).toList());
        requireUnique(a.moistureRecords().stream().map(MoistureSnapshot::id).toList());
        requireUnique(a.batchReviews().stream().map(BatchReviewSnapshot::id).toList());
        requireUnique(a.storageViolations().stream().map(ViolationSnapshot::id).toList());
        requireUnique(a.certificates().stream().map(CertificateSnapshot::id).toList());
        requireUnique(a.auditLogs().stream().map(AuditSnapshot::id).toList());
        requireUniqueStrings(a.users().stream().map(UserSnapshot::email).toList(), true);
        requireUniqueStrings(a.sampleTypes().stream().map(TypeSnapshot::name).toList(), true);
        requireUniqueStrings(a.batches().stream().map(BatchSnapshot::code).toList(), false);
        requireUniqueStrings(a.samples().stream().map(SampleSnapshot::code).toList(), false);
        requireUniqueStrings(a.samples().stream().map(SampleSnapshot::tagCode).filter(java.util.Objects::nonNull).toList(), false);
        requireUniqueStrings(a.devices().stream().map(DeviceSnapshot::serial).toList(), false);
        requireUniqueStrings(a.certificates().stream().map(CertificateSnapshot::fingerprintSha256).toList(), true);
        if (a.users().stream().anyMatch(u -> u.email() == null || u.email().length() > 254
                        || u.displayName() == null || u.displayName().isBlank() || u.displayName().length() > 100 || u.role() == null)
                || a.originPlaces().stream().anyMatch(p -> p.name() == null || p.name().isBlank() || p.name().length() > 200
                        || (p.latitude() != null && (p.latitude() < -90 || p.latitude() > 90))
                        || (p.longitude() != null && (p.longitude() < -180 || p.longitude() > 180)))
                || a.sampleTypes().stream().anyMatch(t -> t.name() == null || t.name().isBlank() || t.name().length() > 100
                        || invalidRange(t.minTemperature(), t.maxTemperature()) || invalidRange(t.minHumidity(), t.maxHumidity()))
                || a.batches().stream().anyMatch(b -> b.code() == null || b.code().isBlank() || b.code().length() > 40
                        || b.initialMassG() == null || b.initialMassG().signum() <= 0
                        || b.lossTolerance() == null || b.lossTolerance().signum() < 0
                        || b.lossTolerance().compareTo(BigDecimal.ONE) > 0 || b.collectedOn() == null)
                || a.devices().stream().anyMatch(d -> d.serial() == null || d.serial().isBlank()
                        || d.serial().length() > 64 || d.name() == null || d.name().isBlank() || d.name().length() > 100)
                || a.samples().stream().anyMatch(s -> s.code() == null || s.code().isBlank() || s.code().length() > 40
                        || s.name() == null || s.name().isBlank() || s.name().length() > 200 || s.state() == null
                        || s.createdAt() == null || (s.description() != null && s.description().length() > 4000))
                || a.operations().stream().anyMatch(o -> o.type() == null || o.performedAt() == null)
                || a.measurements().stream().anyMatch(m -> m.massG() == null || m.massG().signum() < 0
                        || m.measuredAt() == null || m.receivedAt() == null
                        || (m.humidityPct() != null && (m.humidityPct().signum() < 0 || m.humidityPct().compareTo(new BigDecimal("100")) > 0)))
                || a.moistureRecords().stream().anyMatch(m -> m.wetMassG() == null || m.wetMassG().signum() <= 0
                        || m.dryMassG() == null || m.dryMassG().signum() < 0 || m.dryMassG().compareTo(m.wetMassG()) > 0
                        || m.moisturePct() == null || m.moisturePct().signum() < 0
                        || m.moisturePct().compareTo(new BigDecimal("100")) > 0)
                || a.batchReviews().stream().anyMatch(r -> r.explanation() == null || r.explanation().isBlank()
                        || r.explanation().length() > 2000)
                || a.certificates().stream().anyMatch(c -> c.type() == null || c.subject() == null
                        || c.serialNumber() == null || c.fingerprintSha256() == null || c.registeredAt() == null
                        || (c.registeredBy() != null && users.findById(c.registeredBy()).isEmpty()))
                || a.auditLogs().stream().anyMatch(audit -> audit.action() == null || audit.action().length() > 16
                        || audit.resourcePath() == null || audit.resourcePath().length() > 512
                        || (audit.actorId() != null && users.findById(audit.actorId()).isEmpty()))
                || a.storageViolations().stream().anyMatch(v -> v.dimension() == null || v.startedAt() == null
                        || v.durationSeconds() <= 0 || (v.endedAt() != null && v.endedAt().isBefore(v.startedAt())))) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
        Set<String> packetKeys = new HashSet<>();
        if (a.measurements().stream().anyMatch(m -> m.packetId() == null
                || !packetKeys.add(m.deviceId() + ":" + m.packetId()))) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
        if (!Set.of(SystemSettingsService.DEFAULT_LOSS_TOLERANCE,
                SystemSettingsService.STORAGE_VIOLATION_DURATION).containsAll(a.settings().keySet())
                || !a.settings().keySet().containsAll(Set.of(SystemSettingsService.DEFAULT_LOSS_TOLERANCE,
                SystemSettingsService.STORAGE_VIOLATION_DURATION))) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
        BigDecimal tolerance = new BigDecimal(a.settings().get(SystemSettingsService.DEFAULT_LOSS_TOLERANCE));
        Duration duration = Duration.parse(a.settings().get(SystemSettingsService.STORAGE_VIOLATION_DURATION));
        if (tolerance.signum() < 0 || tolerance.compareTo(BigDecimal.ONE) > 0
                || duration.compareTo(Duration.ofSeconds(1)) < 0 || duration.compareTo(Duration.ofDays(365)) > 0) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
    }

    private void validateUsersAndReferences(DataArchive a) {
        Map<UUID, AppUser> local = new HashMap<>();
        users.findAll().forEach(u -> local.put(u.getId(), u));
        for (UserSnapshot snap : a.users()) {
            AppUser current = local.get(snap.id());
            if (current == null || !current.getEmail().equalsIgnoreCase(snap.email())) {
                throw ApiException.conflict("error.archiveUsers");
            }
        }
        Set<UUID> userIds = local.keySet();
        Set<UUID> placeIds = ids(a.originPlaces().stream().map(PlaceSnapshot::id).toList());
        Set<UUID> typeIds = ids(a.sampleTypes().stream().map(TypeSnapshot::id).toList());
        Set<UUID> batchIds = ids(a.batches().stream().map(BatchSnapshot::id).toList());
        Set<UUID> sampleIds = ids(a.samples().stream().map(SampleSnapshot::id).toList());
        Set<UUID> deviceIds = ids(a.devices().stream().map(DeviceSnapshot::id).toList());
        if (a.batches().stream().anyMatch(b -> !placeIds.contains(b.originPlaceId()))
                || a.samples().stream().anyMatch(s -> !batchIds.contains(s.batchId()) || !typeIds.contains(s.sampleTypeId()))
                || a.operations().stream().anyMatch(o -> !sampleIds.contains(o.sampleId()) || (o.userId() != null && !userIds.contains(o.userId())))
                || a.measurements().stream().anyMatch(m -> !sampleIds.contains(m.sampleId()) || !deviceIds.contains(m.deviceId()))
                || a.moistureRecords().stream().anyMatch(m -> !sampleIds.contains(m.sampleId()) || !userIds.contains(m.recordedBy()))
                || a.batchReviews().stream().anyMatch(r -> !batchIds.contains(r.batchId()) || !userIds.contains(r.recordedBy()))
                || a.storageViolations().stream().anyMatch(v -> !sampleIds.contains(v.sampleId()))) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
    }

    private void validateCertificateSnapshot(CertificateSnapshot snapshot) {
        var parsed = CertificateManagementService.parse(snapshot.certificatePem());
        var cert = parsed.certificate();
        if (!parsed.fingerprint().equalsIgnoreCase(snapshot.fingerprintSha256())
                || !cert.getSubjectX500Principal().getName().equals(snapshot.subject())
                || !cert.getSerialNumber().toString(16).equalsIgnoreCase(snapshot.serialNumber())
                || !cert.getNotBefore().toInstant().equals(snapshot.validFrom())
                || !cert.getNotAfter().toInstant().equals(snapshot.expiresAt())) {
            throw ApiException.badRequest("error.archiveInvalid");
        }
    }

    private void savePlaces(DataArchive a) {
        places.saveAll(a.originPlaces().stream().map(s -> {
            var x = new OriginPlace(); x.setId(s.id()); x.setName(s.name()); x.setLatitude(s.latitude()); x.setLongitude(s.longitude()); return x;
        }).toList()); places.flush();
    }
    private void saveTypes(DataArchive a) {
        types.saveAll(a.sampleTypes().stream().map(s -> {
            var x = new SampleType(); x.setId(s.id()); x.setName(s.name()); x.setMinTemperature(s.minTemperature()); x.setMaxTemperature(s.maxTemperature()); x.setMinHumidity(s.minHumidity()); x.setMaxHumidity(s.maxHumidity()); return x;
        }).toList()); types.flush();
    }
    private void saveBatches(DataArchive a) {
        batches.saveAll(a.batches().stream().map(s -> {
            var x = new Batch(); x.setId(s.id()); x.setCode(s.code()); x.setOriginPlace(places.getReferenceById(s.originPlaceId())); x.setInitialMassG(s.initialMassG()); x.setLossTolerance(s.lossTolerance()); x.setCollectedOn(s.collectedOn()); return x;
        }).toList()); batches.flush();
    }
    private void saveSamples(DataArchive a) {
        samples.saveAll(a.samples().stream().map(s -> {
            var x = new Sample(); x.setId(s.id()); x.setCode(s.code()); x.setName(s.name()); x.setBatch(batches.getReferenceById(s.batchId())); x.setSampleType(types.getReferenceById(s.sampleTypeId())); x.setState(s.state()); x.setTagCode(s.tagCode()); x.setDescription(s.description()); x.setVersion(s.version()); x.setCreatedAt(s.createdAt()); return x;
        }).toList()); samples.flush();
    }
    private void saveOperations(DataArchive a) {
        operations.saveAll(a.operations().stream().map(s -> {
            var x = new SampleOperation(); x.setId(s.id()); x.setSample(samples.getReferenceById(s.sampleId())); x.setUser(s.userId() == null ? null : users.getReferenceById(s.userId())); x.setType(s.type()); x.setNote(s.note()); x.setPerformedAt(s.performedAt()); return x;
        }).toList()); operations.flush();
    }
    private void saveMeasurements(DataArchive a) {
        measurements.saveAll(a.measurements().stream().map(s -> {
            var x = new Measurement(); x.setId(s.id()); x.setPacketId(s.packetId()); x.setDevice(devices.getReferenceById(s.deviceId())); x.setSample(samples.getReferenceById(s.sampleId())); x.setMassG(s.massG()); x.setTemperatureC(s.temperatureC()); x.setHumidityPct(s.humidityPct()); x.setMeasuredAt(s.measuredAt()); x.setReceivedAt(s.receivedAt()); return x;
        }).toList()); measurements.flush();
    }
    private void saveMoisture(DataArchive a) {
        moistureRecords.saveAll(a.moistureRecords().stream().map(s -> {
            var x = new MoistureRecord(); x.setId(s.id()); x.setSample(samples.getReferenceById(s.sampleId())); x.setWetMassG(s.wetMassG()); x.setDryMassG(s.dryMassG()); x.setMoisturePct(s.moisturePct()); x.setRecordedBy(users.getReferenceById(s.recordedBy())); x.setRecordedAt(s.recordedAt()); return x;
        }).toList()); moistureRecords.flush();
    }
    private void saveReviews(DataArchive a) {
        reviews.saveAll(a.batchReviews().stream().map(s -> {
            var x = new BatchBalanceReview(); x.setId(s.id()); x.setBatch(batches.getReferenceById(s.batchId())); x.setExplanation(s.explanation()); x.setRecordedBy(users.getReferenceById(s.recordedBy())); x.setRecordedAt(s.recordedAt()); return x;
        }).toList()); reviews.flush();
    }
    private void saveViolations(DataArchive a) {
        violations.saveAll(a.storageViolations().stream().map(s -> {
            var x = new StorageViolation(); x.setId(s.id()); x.setSample(samples.getReferenceById(s.sampleId())); x.setDimension(s.dimension()); x.setStartedAt(s.startedAt()); x.setEndedAt(s.endedAt()); x.setDurationSeconds(s.durationSeconds()); x.setMinimumValue(s.minimumValue()); x.setMaximumValue(s.maximumValue()); x.setCreatedAt(s.createdAt()); return x;
        }).toList()); violations.flush();
    }

    private void replaceSettings(Map<String, String> archiveSettings, UUID actorId) {
        settings.deleteAllInBatch();
        settings.flush();
        archiveSettings.forEach((key, value) -> {
            var row = new SystemSetting(); row.setKey(key); row.setValue(value); row.setUpdatedBy(actorId); row.setUpdatedAt(Instant.now()); settings.save(row);
        });
        settings.flush();
    }

    private void restoreCertificates(List<CertificateSnapshot> archive) {
        Set<String> fingerprints = new HashSet<>();
        archive.forEach(c -> fingerprints.add(c.fingerprintSha256().toLowerCase()));
        certificates.findAll().stream().filter(c -> !fingerprints.contains(c.getFingerprintSha256().toLowerCase()))
                .forEach(c -> { if (c.getRevokedAt() == null) c.setRevokedAt(Instant.now()); });
        for (CertificateSnapshot s : archive) {
            var c = certificates.findByFingerprintSha256(s.fingerprintSha256()).orElse(null);
            if (c == null) {
                c = new ManagedCertificate();
                c.setId(s.id());
            }
            c.setCertificateType(s.type()); c.setSubject(s.subject()); c.setSerialNumber(s.serialNumber());
            c.setFingerprintSha256(s.fingerprintSha256()); c.setCertificatePem(s.certificatePem());
            c.setValidFrom(s.validFrom()); c.setExpiresAt(s.expiresAt()); c.setRegisteredBy(s.registeredBy());
            c.setRegisteredAt(s.registeredAt()); c.setRevokedAt(s.revokedAt()); certificates.save(c);
        }
        certificates.flush();
    }

    private void restoreAuditLogs(List<AuditSnapshot> archive) {
        Set<UUID> existing = new HashSet<>(); auditLogs.findAll().forEach(a -> existing.add(a.getId()));
        List<AuditLog> rows = archive.stream().filter(s -> !existing.contains(s.id())).map(s -> {
            var x = new AuditLog(); x.setId(s.id()); x.setActorId(s.actorId()); x.setActorRole(s.actorRole());
            x.setAction(s.action()); x.setResourcePath(s.resourcePath()); x.setHttpStatus(s.httpStatus());
            x.setRequestId(s.requestId()); x.setOccurredAt(s.occurredAt()); return x;
        }).toList();
        auditLogs.saveAll(rows); auditLogs.flush();
    }

    private String randomKeyHash() {
        byte[] key = new byte[32]; random.nextBytes(key);
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(key));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    private static int totalRows(DataArchive a) {
        return a.users().size() + a.originPlaces().size() + a.sampleTypes().size() + a.batches().size()
                + a.samples().size() + a.operations().size() + a.devices().size() + a.measurements().size()
                + a.moistureRecords().size() + a.batchReviews().size() + a.storageViolations().size()
                + a.certificates().size() + a.auditLogs().size();
    }

    private static Set<UUID> ids(List<UUID> values) { return new HashSet<>(values); }
    private static boolean invalidRange(BigDecimal min, BigDecimal max) {
        return min != null && max != null && min.compareTo(max) > 0;
    }
    private static void checkArchiveSize(String archive) {
        if (archive == null || archive.length() > MAX_ARCHIVE_CHARS) {
            throw ApiException.badRequest("error.archiveTooLarge");
        }
    }
    private static void requireConfirmation(boolean confirmed) {
        if (!confirmed) throw ApiException.badRequest("error.restoreConfirmation");
    }
    private static void requireUnique(List<UUID> ids) {
        if (ids.contains(null) || new HashSet<>(ids).size() != ids.size()) throw ApiException.badRequest("error.archiveInvalid");
    }
    private static void requireUniqueStrings(List<String> values, boolean ignoreCase) {
        Set<String> normalized = new HashSet<>();
        for (String value : values) {
            if (value == null || value.isBlank()) throw ApiException.badRequest("error.archiveInvalid");
            String key = ignoreCase ? value.toLowerCase(java.util.Locale.ROOT) : value;
            if (!normalized.add(key)) throw ApiException.badRequest("error.archiveInvalid");
        }
    }
    private String write(Object value) {
        try { return objectMapper.writeValueAsString(value); }
        catch (JsonProcessingException ex) { throw new IllegalStateException(ex); }
    }
    private void rows(StringBuilder out, String name, List<?> values) {
        values.forEach(value -> append(out, name, write(value)));
    }
    private static void append(StringBuilder out, String section, String payload) {
        out.append(csvEscape(section)).append(',').append(csvEscape(payload)).append("\r\n");
    }
    private static String csvEscape(String value) { return "\"" + value.replace("\"", "\"\"") + "\""; }
    private <T> List<T> readRows(Map<String, List<String>> sections, String name, Class<T> type) throws IOException {
        List<T> out = new ArrayList<>();
        for (String value : sections.getOrDefault(name, List.of())) out.add(objectMapper.readValue(value, type));
        return out;
    }
    private static String required(Map<String, List<String>> values, String name) {
        List<String> rows = values.get(name);
        if (rows == null || rows.isEmpty()) throw ApiException.badRequest("error.archiveInvalid");
        return rows.getFirst();
    }
    private static Map<String, List<String>> parseCsv(String csv) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        String[] lines = csv.split("\\r?\\n");
        if (lines.length < 2 || !"section,payload".equals(lines[0])) throw ApiException.badRequest("error.archiveInvalid");
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) continue;
            List<String> fields = parseCsvLine(lines[i]);
            if (fields.size() != 2) throw ApiException.badRequest("error.archiveInvalid");
            result.computeIfAbsent(fields.getFirst(), ignored -> new ArrayList<>()).add(fields.get(1));
        }
        return result;
    }
    private static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>(); StringBuilder field = new StringBuilder(); boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') { field.append('"'); i++; }
                else quoted = !quoted;
            } else if (ch == ',' && !quoted) { fields.add(field.toString()); field.setLength(0); }
            else field.append(ch);
        }
        if (quoted) throw ApiException.badRequest("error.archiveInvalid");
        fields.add(field.toString()); return fields;
    }

    public record RestoreResult(int restoredSamples, int restoredMeasurements, int devicesCreatedDisabled) { }
    public record BackupResponse(UUID id, Instant createdAt, UUID createdBy) { }
}



