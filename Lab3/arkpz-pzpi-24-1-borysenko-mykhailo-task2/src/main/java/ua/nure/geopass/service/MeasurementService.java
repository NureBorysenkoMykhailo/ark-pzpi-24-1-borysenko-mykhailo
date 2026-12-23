package ua.nure.geopass.service;

import io.micrometer.core.instrument.MeterRegistry;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.domain.*;
import ua.nure.geopass.dto.*;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.*;

/** Registration of devices and acceptance of measurement packets. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasurementService {
    private static final int KEY_BYTES = 32;
    private static final String COUNTER = "geopass.measurements";

    private final DeviceRepository devices;
    private final MeasurementWriter writer;
    private final SampleRepository samples;
    private final SampleOperationRepository operations;
    private final StorageViolationService storageViolations;
    private final MeterRegistry metrics;
    private final SecureRandom random = new SecureRandom();

    /** Registers a device. The key is returned once; only its hash is stored. */
    public DeviceResponse registerDevice(DeviceRequest request) {
        byte[] bytes = new byte[KEY_BYTES];
        random.nextBytes(bytes);
        String key = HexFormat.of().formatHex(bytes);
        var device = new Device();
        device.setSerial(request.serial());
        device.setName(request.name());
        device.setKeyHash(sha256(key));
        devices.save(device);
        log.info("Device registered: id={}, serial={}", device.getId(), device.getSerial());
        return new DeviceResponse(device.getId(), device.getSerial(), key);
    }

    /** Replaces a device key and returns the new secret once. */
    public DeviceResponse rotateDeviceKey(UUID deviceId) {
        Device device = devices.findById(deviceId).orElseThrow(ApiException::notFound);
        byte[] bytes = new byte[KEY_BYTES];
        random.nextBytes(bytes);
        String key = HexFormat.of().formatHex(bytes);
        device.setKeyHash(sha256(key));
        device.setActive(true);
        log.info("Device key rotated: id={}, serial={}", device.getId(), device.getSerial());
        return new DeviceResponse(device.getId(), device.getSerial(), key);
    }

    /**
     * Stores a measurement packet. Sending the same packet again creates no duplicate.
     *
     * @return true if a new measurement was stored, false if the packet was a duplicate
     */
    public boolean accept(String serial, String key, MeasurementRequest request) {
        return metrics.timer("geopass.measurements.accept.time")
                .record(() -> store(serial, key, request));
    }

    private boolean store(String serial, String key, MeasurementRequest request) {
        Device device = authenticate(serial, key);
        Sample sample = samples.findByTagCode(request.tagCode()).orElseThrow(() -> {
            metrics.counter(COUNTER, "result", "unknown_tag").increment();
            return ApiException.notFound();
        });

        var measurement = new Measurement();
        measurement.setId(UUID.randomUUID());
        measurement.setPacketId(request.packetId());
        measurement.setDevice(device);
        measurement.setSample(sample);
        measurement.setMassG(request.massG());
        measurement.setTemperatureC(request.temperatureC());
        measurement.setHumidityPct(request.humidityPct());
        measurement.setMeasuredAt(request.measuredAt());
        if (writer.insertIfAbsent(measurement) == 0) {
            metrics.counter(COUNTER, "result", "duplicate").increment();
            log.debug("Duplicate packet ignored: device={}, packet={}", serial, request.packetId());
            return false;
        }

        // Weighing an already measured sample again does not change its state.
        // An invalid transition throws and rolls back the insert above.
        if (sample.getState() != SampleState.MEASURED) {
            sample.moveTo(SampleState.MEASURED);
        }
        var operation = new SampleOperation();
        operation.setSample(sample);
        operation.setType(OperationType.MEASURE);
        operation.setNote(serial);
        operations.save(operation);
        storageViolations.recompute(sample.getId());

        metrics.counter(COUNTER, "result", "accepted").increment();
        log.info("Measurement accepted: device={}, sample={}", serial, sample.getId());
        return true;
    }

    private Device authenticate(String serial, String key) {
        return devices.findBySerialAndActiveTrue(serial)
                // Constant-time comparison of the hashes prevents timing attacks.
                .filter(d -> MessageDigest.isEqual(
                        d.getKeyHash().getBytes(StandardCharsets.UTF_8),
                        sha256(key).getBytes(StandardCharsets.UTF_8)))
                .orElseThrow(() -> {
                    metrics.counter(COUNTER, "result", "unauthorized").increment();
                    log.warn("Device authentication failed: serial={}", serial);
                    return ApiException.unauthorized("error.credentials");
                });
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}
