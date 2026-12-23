package ua.nure.geopass.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.dto.MeasurementAggregateResponse;
import ua.nure.geopass.dto.SampleComparisonResponse;
import ua.nure.geopass.dto.StorageViolationResponse;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.MeasurementRepository;
import ua.nure.geopass.repository.MoistureRecordRepository;
import ua.nure.geopass.repository.SampleRepository;
import ua.nure.geopass.repository.StorageViolationRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SampleAnalyticsService {
    private static final Duration MAX_AGGREGATE_RANGE = Duration.ofDays(366);
    private static final long MAX_AGGREGATE_READINGS = 250_000;
    private final SampleRepository samples;
    private final MeasurementRepository measurements;
    private final MoistureRecordRepository moistureRecords;
    private final StorageViolationRepository violations;

    public SampleComparisonResponse compare(UUID firstId, UUID secondId) {
        if (firstId.equals(secondId)) {
            throw ApiException.badRequest("error.compareDistinctSamples");
        }
        if (!samples.existsById(firstId) || !samples.existsById(secondId)) {
            throw ApiException.notFound();
        }
        var first = metrics(firstId);
        var second = metrics(secondId);
        return new SampleComparisonResponse(first, second,
                BusinessCalculations.absoluteDifference(first.latestMassG(), second.latestMassG()),
                BusinessCalculations.absoluteDifference(first.latestMoisturePct(), second.latestMoisturePct()),
                BusinessCalculations.absoluteDifference(first.latestTemperatureC(), second.latestTemperatureC()),
                BusinessCalculations.absoluteDifference(first.latestHumidityPct(), second.latestHumidityPct()));
    }

    public List<MeasurementAggregateResponse> aggregates(UUID sampleId, UUID batchId,
            Instant from, Instant to) {
        if (from == null || to == null || !from.isBefore(to)
                || Duration.between(from, to).compareTo(MAX_AGGREGATE_RANGE) > 0) {
            throw ApiException.badRequest("error.aggregateRange");
        }
        if (sampleId != null && !samples.existsById(sampleId)) {
            throw ApiException.notFound();
        }
        if (measurements.countForAggregation(sampleId, batchId, from, to) > MAX_AGGREGATE_READINGS) {
            throw ApiException.badRequest("error.aggregateTooLarge");
        }
        return MeasurementAggregateCalculator.aggregate(
                measurements.findForAggregation(sampleId, batchId, from, to));
    }

    public List<StorageViolationResponse> violations(UUID sampleId) {
        if (!samples.existsById(sampleId)) {
            throw ApiException.notFound();
        }
        return violations.findBySampleIdOrderByStartedAtDesc(sampleId).stream()
                .map(StorageViolationResponse::from).toList();
    }

    private SampleComparisonResponse.SampleMetrics metrics(UUID sampleId) {
        var latest = measurements.findFirstBySampleIdOrderByMeasuredAtDescIdDesc(sampleId).orElse(null);
        var latestMoisture = moistureRecords.findBySampleIdOrderByRecordedAtDesc(sampleId)
                .stream().findFirst().orElse(null);
        long violationSeconds = violations.findBySampleIdOrderByStartedAtDesc(sampleId).stream()
                .mapToLong(ua.nure.geopass.domain.StorageViolation::getDurationSeconds).sum();
        return new SampleComparisonResponse.SampleMetrics(sampleId,
                latest == null ? null : latest.getMassG(),
                latest == null ? null : latest.getMeasuredAt(),
                latestMoisture == null ? null : latestMoisture.getMoisturePct(),
                latest == null ? null : latest.getTemperatureC(),
                latest == null ? null : latest.getHumidityPct(), violationSeconds);
    }

}

