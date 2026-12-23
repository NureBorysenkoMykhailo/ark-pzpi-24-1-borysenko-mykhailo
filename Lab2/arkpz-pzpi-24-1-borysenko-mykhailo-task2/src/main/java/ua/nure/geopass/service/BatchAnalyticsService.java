package ua.nure.geopass.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.domain.BatchBalanceReview;
import ua.nure.geopass.dto.BatchBalanceResponse;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.BatchBalanceReviewRepository;
import ua.nure.geopass.repository.BatchRepository;
import ua.nure.geopass.repository.MeasurementRepository;
import ua.nure.geopass.repository.SampleRepository;
import ua.nure.geopass.repository.AppUserRepository;

@Service
@RequiredArgsConstructor
@Transactional
public class BatchAnalyticsService {
    private final BatchRepository batches;
    private final SampleRepository samples;
    private final MeasurementRepository measurements;
    private final BatchBalanceReviewRepository reviews;
    private final AppUserRepository users;

    @Transactional(readOnly = true)
    public BatchBalanceResponse balance(UUID batchId) {
        var batch = batches.findById(batchId).orElseThrow(ApiException::notFound);
        BigDecimal sum = BigDecimal.ZERO;
        long measured = 0;
        long unmeasured = 0;
        for (var sample : samples.findByBatchIdOrderByCode(batchId)) {
            var latest = measurements.findFirstBySampleIdOrderByMeasuredAtDescIdDesc(sample.getId());
            if (latest.isPresent()) {
                sum = sum.add(latest.get().getMassG());
                measured++;
            } else {
                unmeasured++;
            }
        }
        boolean complete = unmeasured == 0;
        BigDecimal delta = complete
                ? BusinessCalculations.batchDelta(batch.getInitialMassG(), sum) : null;
        BigDecimal allowance = BusinessCalculations.allowedBatchDelta(
                batch.getInitialMassG(), batch.getLossTolerance());
        boolean discrepancy = complete && !BusinessCalculations.withinTolerance(delta, allowance);
        var review = discrepancy ? reviews.findTopByBatchIdOrderByRecordedAtDesc(batchId).orElse(null) : null;
        return new BatchBalanceResponse(batchId, complete, measured, unmeasured,
                batch.getInitialMassG(), sum, delta, allowance, discrepancy,
                review == null ? null : review.getExplanation(),
                review == null ? null : review.getRecordedAt());
    }

    public BatchBalanceResponse explain(UUID batchId, String explanation, UUID curatorId) {
        var current = balance(batchId);
        if (!current.complete() || !current.discrepancy()) {
            throw ApiException.conflict("error.noBatchDiscrepancy");
        }
        var review = new BatchBalanceReview();
        review.setId(UUID.randomUUID());
        review.setBatch(batches.getReferenceById(batchId));
        review.setExplanation(explanation.trim());
        review.setRecordedBy(users.getReferenceById(curatorId));
        review.setRecordedAt(Instant.now());
        reviews.save(review);
        return balance(batchId);
    }
}

