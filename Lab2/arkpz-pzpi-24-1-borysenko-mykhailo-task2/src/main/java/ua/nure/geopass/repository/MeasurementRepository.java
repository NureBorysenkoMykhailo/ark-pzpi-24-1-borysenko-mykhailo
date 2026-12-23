package ua.nure.geopass.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ua.nure.geopass.domain.Measurement;

/** Data access for {@link Measurement}. */
public interface MeasurementRepository extends JpaRepository<Measurement, UUID> {
    List<Measurement> findTop100BySampleIdOrderByMeasuredAtDesc(UUID sampleId);

    List<Measurement> findBySampleIdOrderByMeasuredAtAscIdAsc(UUID sampleId);

    java.util.Optional<Measurement> findFirstBySampleIdOrderByMeasuredAtDescIdDesc(UUID sampleId);

    @Query("""
            SELECT m FROM Measurement m JOIN FETCH m.sample s JOIN FETCH s.batch
            WHERE m.measuredAt >= :from AND m.measuredAt < :to
              AND (:sampleId IS NULL OR s.id = :sampleId)
              AND (:batchId IS NULL OR s.batch.id = :batchId)
            ORDER BY m.measuredAt ASC, m.id ASC
            """)
    List<Measurement> findForAggregation(@Param("sampleId") UUID sampleId,
            @Param("batchId") UUID batchId, @Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT COUNT(m) FROM Measurement m
            WHERE m.measuredAt >= :from AND m.measuredAt < :to
              AND (:sampleId IS NULL OR m.sample.id = :sampleId)
              AND (:batchId IS NULL OR m.sample.batch.id = :batchId)
            """)
    long countForAggregation(@Param("sampleId") UUID sampleId, @Param("batchId") UUID batchId,
            @Param("from") Instant from, @Param("to") Instant to);
}
