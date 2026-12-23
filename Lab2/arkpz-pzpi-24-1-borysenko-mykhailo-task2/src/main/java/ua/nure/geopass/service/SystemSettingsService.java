package ua.nure.geopass.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.domain.SystemSetting;
import ua.nure.geopass.dto.AdministrationDtos.SystemSettingsRequest;
import ua.nure.geopass.dto.AdministrationDtos.SystemSettingsResponse;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.SystemSettingRepository;

@Service
@RequiredArgsConstructor
@Transactional
public class SystemSettingsService {
    public static final String DEFAULT_LOSS_TOLERANCE = "default_loss_tolerance";
    public static final String STORAGE_VIOLATION_DURATION = "storage_violation_duration";
    private static final BigDecimal FALLBACK_TOLERANCE = new BigDecimal("0.0100");
    private static final Duration FALLBACK_DURATION = Duration.ofHours(1);
    private final SystemSettingRepository settings;

    @Transactional(readOnly = true)
    public SystemSettingsResponse get() {
        BigDecimal tolerance = new BigDecimal(value(DEFAULT_LOSS_TOLERANCE, FALLBACK_TOLERANCE.toPlainString()));
        String duration = value(STORAGE_VIOLATION_DURATION, FALLBACK_DURATION.toString());
        var row = settings.findAll().stream()
                .max(java.util.Comparator.comparing(SystemSetting::getUpdatedAt)).orElse(null);
        return new SystemSettingsResponse(tolerance, duration,
                row == null ? null : row.getUpdatedBy(), row == null ? null : row.getUpdatedAt());
    }

    public SystemSettingsResponse update(SystemSettingsRequest request, UUID actorId) {
        if (request.defaultLossTolerance() == null && request.storageViolationDuration() == null) {
            throw ApiException.badRequest("error.settingInvalid");
        }
        if (request.defaultLossTolerance() != null) {
            set(DEFAULT_LOSS_TOLERANCE, request.defaultLossTolerance().toPlainString(), actorId);
        }
        if (request.storageViolationDuration() != null) {
            Duration duration = parseDuration(request.storageViolationDuration());
            if (duration.compareTo(Duration.ofSeconds(1)) < 0 || duration.compareTo(Duration.ofDays(365)) > 0) {
                throw ApiException.badRequest("error.settingInvalid");
            }
            set(STORAGE_VIOLATION_DURATION, duration.toString(), actorId);
        }
        return get();
    }

    @Transactional(readOnly = true)
    public BigDecimal defaultLossTolerance() {
        return new BigDecimal(value(DEFAULT_LOSS_TOLERANCE, FALLBACK_TOLERANCE.toPlainString()));
    }

    @Transactional(readOnly = true)
    public Duration violationDuration(Duration fallback) {
        return parseDuration(value(STORAGE_VIOLATION_DURATION, fallback.toString()));
    }

    private void set(String key, String value, UUID actorId) {
        SystemSetting setting = settings.findById(key).orElseGet(SystemSetting::new);
        setting.setKey(key);
        setting.setValue(value);
        setting.setUpdatedBy(actorId);
        setting.setUpdatedAt(Instant.now());
        settings.save(setting);
    }

    private String value(String key, String fallback) {
        return settings.findById(key).map(SystemSetting::getValue).orElse(fallback);
    }

    private static Duration parseDuration(String text) {
        try {
            return Duration.parse(text);
        } catch (RuntimeException ex) {
            throw ApiException.badRequest("error.settingInvalid");
        }
    }
}

