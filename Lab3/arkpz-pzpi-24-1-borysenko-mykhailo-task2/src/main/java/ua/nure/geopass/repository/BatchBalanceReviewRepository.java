package ua.nure.geopass.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.nure.geopass.domain.BatchBalanceReview;

public interface BatchBalanceReviewRepository extends JpaRepository<BatchBalanceReview, UUID> {
    Optional<BatchBalanceReview> findTopByBatchIdOrderByRecordedAtDesc(UUID batchId);
}

