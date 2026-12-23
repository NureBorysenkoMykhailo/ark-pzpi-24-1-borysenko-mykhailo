package ua.nure.geopass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import ua.nure.geopass.domain.Device;
import ua.nure.geopass.domain.Sample;
import ua.nure.geopass.domain.SampleOperation;
import ua.nure.geopass.domain.SampleState;
import ua.nure.geopass.dto.DeviceRequest;
import ua.nure.geopass.dto.DeviceResponse;
import ua.nure.geopass.dto.MeasurementRequest;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.DeviceRepository;
import ua.nure.geopass.repository.MeasurementWriter;
import ua.nure.geopass.repository.SampleOperationRepository;
import ua.nure.geopass.repository.SampleRepository;

@ExtendWith(MockitoExtension.class)
class MeasurementServiceTest {
    private static final String TAG = "04A1B2C3";

    @Mock DeviceRepository devices;
    @Mock MeasurementWriter writer;
    @Mock SampleRepository samples;
    @Mock SampleOperationRepository operations;
    @Mock StorageViolationService storageViolations;

    private final SimpleMeterRegistry metrics = new SimpleMeterRegistry();
    private MeasurementService service;
    private DeviceResponse device;
    private Sample sample;

    @BeforeEach
    void setUp() {
        service = new MeasurementService(devices, writer, samples, operations, storageViolations, metrics);
        // Register a device and make the repository return the stored entity.
        device = service.registerDevice(new DeviceRequest("ST-1", "Station"));
        ArgumentCaptor<Device> saved = ArgumentCaptor.forClass(Device.class);
        verify(devices).save(saved.capture());
        when(devices.findBySerialAndActiveTrue("ST-1")).thenReturn(Optional.of(saved.getValue()));

        sample = new Sample();
        sample.setState(SampleState.MARKED);
    }

    private MeasurementRequest packet() {
        return new MeasurementRequest(UUID.randomUUID(), TAG, new BigDecimal("245.30"),
                new BigDecimal("21.5"), new BigDecimal("44"), Instant.now());
    }

    @Test
    void wrongKeyIsRejected() {
        ApiException error = assertThrows(ApiException.class,
                () -> service.accept("ST-1", "wrong-key", packet()));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatus());
        verify(writer, never()).insertIfAbsent(any());
    }

    @Test
    void newPacketIsStoredAndSampleBecomesMeasured() {
        when(samples.findByTagCode(TAG)).thenReturn(Optional.of(sample));
        when(writer.insertIfAbsent(any())).thenReturn(1);

        assertTrue(service.accept("ST-1", device.key(), packet()));

        assertEquals(SampleState.MEASURED, sample.getState());
        verify(operations).save(any(SampleOperation.class));
        verify(storageViolations).recompute(sample.getId());
    }

    @Test
    void duplicatePacketChangesNothing() {
        when(samples.findByTagCode(TAG)).thenReturn(Optional.of(sample));
        when(writer.insertIfAbsent(any())).thenReturn(0);

        assertFalse(service.accept("ST-1", device.key(), packet()));

        assertEquals(SampleState.MARKED, sample.getState());
        verify(operations, never()).save(any());
        verify(storageViolations, never()).recompute(any());
    }

    @Test
    void unknownTagGivesNotFound() {
        when(samples.findByTagCode(TAG)).thenReturn(Optional.empty());

        ApiException error = assertThrows(ApiException.class,
                () -> service.accept("ST-1", device.key(), packet()));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
    }
}
