package ua.nure.geopass.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua.nure.geopass.domain.Batch;
import ua.nure.geopass.domain.Measurement;
import ua.nure.geopass.domain.Sample;
import ua.nure.geopass.repository.AppUserRepository;
import ua.nure.geopass.repository.BatchBalanceReviewRepository;
import ua.nure.geopass.repository.BatchRepository;
import ua.nure.geopass.repository.MeasurementRepository;
import ua.nure.geopass.repository.SampleRepository;

@ExtendWith(MockitoExtension.class)
class BatchAnalyticsServiceTest {
    @Mock BatchRepository batches;
    @Mock SampleRepository samples;
    @Mock MeasurementRepository measurements;
    @Mock BatchBalanceReviewRepository reviews;
    @Mock AppUserRepository users;
    private final UUID batchId = UUID.randomUUID();
    private Batch batch;
    private Sample measured;
    private Sample unmeasured;
    private BatchAnalyticsService service;

    @BeforeEach
    void setUp() {
        batch = new Batch();
        batch.setId(batchId);
        batch.setInitialMassG(new BigDecimal("1000"));
        batch.setLossTolerance(new BigDecimal("0.01"));
        measured = new Sample();
        measured.setId(UUID.randomUUID());
        unmeasured = new Sample();
        unmeasured.setId(UUID.randomUUID());
        service = new BatchAnalyticsService(batches, samples, measurements, reviews, users);
        when(batches.findById(batchId)).thenReturn(Optional.of(batch));
    }

    @Test
    void latestMeasurementForEverySampleIsUsedAndMissingSamplesMakeBalanceIncomplete() {
        when(samples.findByBatchIdOrderByCode(batchId)).thenReturn(List.of(measured, unmeasured));
        when(measurements.findFirstBySampleIdOrderByMeasuredAtDescIdDesc(measured.getId()))
                .thenReturn(Optional.of(measurement(measured, "900")));
        when(measurements.findFirstBySampleIdOrderByMeasuredAtDescIdDesc(unmeasured.getId()))
                .thenReturn(Optional.empty());

        var balance = service.balance(batchId);

        assertFalse(balance.complete());
        assertEquals(1, balance.measuredSamples());
        assertEquals(1, balance.unmeasuredSamples());
        assertNull(balance.deltaG());
        assertFalse(balance.discrepancy());
    }

    @Test
    void completeBalanceUsesFractionalToleranceAndFlagsOnlyBeyondBoundary() {
        when(samples.findByBatchIdOrderByCode(batchId)).thenReturn(List.of(measured));
        when(measurements.findFirstBySampleIdOrderByMeasuredAtDescIdDesc(measured.getId()))
                .thenReturn(Optional.of(measurement(measured, "990")));

        var atBoundary = service.balance(batchId);
        assertTrue(atBoundary.complete());
        assertEquals(new BigDecimal("10"), atBoundary.deltaG());
        assertEquals(new BigDecimal("10.00"), atBoundary.allowedDeltaG());
        assertFalse(atBoundary.discrepancy());

        when(measurements.findFirstBySampleIdOrderByMeasuredAtDescIdDesc(measured.getId()))
                .thenReturn(Optional.of(measurement(measured, "989.99")));
        var beyondBoundary = service.balance(batchId);
        assertTrue(beyondBoundary.discrepancy());
        assertEquals(new BigDecimal("10.01"), beyondBoundary.deltaG());
    }

    private static Measurement measurement(Sample sample, String mass) {
        var result = new Measurement();
        result.setSample(sample);
        result.setMassG(new BigDecimal(mass));
        return result;
    }
}

