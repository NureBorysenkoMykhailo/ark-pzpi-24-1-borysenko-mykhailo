package ua.nure.geopass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.HashMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua.nure.geopass.domain.SystemSetting;
import ua.nure.geopass.dto.AdministrationDtos.SystemSettingsRequest;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.SystemSettingRepository;

@ExtendWith(MockitoExtension.class)
class SystemSettingsServiceTest {
    @Mock SystemSettingRepository settings;

    @Test
    void readsOnePercentDefaultAndStoredDuration() {
        var tolerance = setting(SystemSettingsService.DEFAULT_LOSS_TOLERANCE, "0.0100");
        var duration = setting(SystemSettingsService.STORAGE_VIOLATION_DURATION, "PT30M");
        when(settings.findById(SystemSettingsService.DEFAULT_LOSS_TOLERANCE)).thenReturn(Optional.of(tolerance));
        when(settings.findById(SystemSettingsService.STORAGE_VIOLATION_DURATION)).thenReturn(Optional.of(duration));

        var service = new SystemSettingsService(settings);
        assertEquals(new BigDecimal("0.0100"), service.defaultLossTolerance());
        assertEquals(java.time.Duration.ofMinutes(30), service.violationDuration(java.time.Duration.ofHours(1)));
    }

    @Test
    void updatesToleranceAndDurationWithActorAndTimestamp() {
        var stored = new HashMap<String, SystemSetting>();
        when(settings.findById(any(String.class))).thenAnswer(invocation ->
                Optional.ofNullable(stored.get(invocation.getArgument(0))));
        when(settings.save(any(SystemSetting.class))).thenAnswer(invocation -> {
            SystemSetting row = invocation.getArgument(0);
            stored.put(row.getKey(), row);
            return row;
        });
        UUID actor = UUID.randomUUID();
        var response = new SystemSettingsService(settings).update(
                new SystemSettingsRequest(new BigDecimal("0.02"), "PT45M"), actor);

        ArgumentCaptor<SystemSetting> saved = ArgumentCaptor.forClass(SystemSetting.class);
        verify(settings, org.mockito.Mockito.times(2)).save(saved.capture());
        assertEquals(actor, saved.getAllValues().getFirst().getUpdatedBy());
        assertEquals("0.02", saved.getAllValues().getFirst().getValue());
        assertEquals("PT45M", saved.getAllValues().get(1).getValue());
        assertEquals(new BigDecimal("0.02"), response.defaultLossTolerance());
        assertEquals("PT45M", response.storageViolationDuration());
    }

    @Test
    void rejectsMalformedOrOutOfRangeDuration() {
        assertThrows(ApiException.class, () -> new SystemSettingsService(settings).update(
                new SystemSettingsRequest(null, "not-a-duration"), UUID.randomUUID()));
        assertThrows(ApiException.class, () -> new SystemSettingsService(settings).update(
                new SystemSettingsRequest(null, "PT0.5S"), UUID.randomUUID()));
        assertThrows(ApiException.class, () -> new SystemSettingsService(settings).update(
                new SystemSettingsRequest(null, "P400D"), UUID.randomUUID()));
    }

    private static SystemSetting setting(String key, String value) {
        var row = new SystemSetting();
        row.setKey(key);
        row.setValue(value);
        row.setUpdatedAt(Instant.now());
        return row;
    }
}


