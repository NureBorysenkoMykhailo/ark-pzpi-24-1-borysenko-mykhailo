package ua.nure.geopass.repository;

import java.util.Optional;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import ua.nure.geopass.domain.Sample;

/** Data access for {@link Sample}. */
public interface SampleRepository extends JpaRepository<Sample, UUID>, JpaSpecificationExecutor<Sample> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sample s WHERE s.tagCode = :tagCode")
    Optional<Sample> findByTagCode(@Param("tagCode") String tagCode);

    List<Sample> findByBatchIdOrderByCode(UUID batchId);
}
