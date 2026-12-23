package ua.nure.geopass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import ua.nure.geopass.domain.SampleOperation;

/** Data access for {@link SampleOperation}. */
public interface SampleOperationRepository extends JpaRepository<SampleOperation, UUID> {
    /** Returns the journal of a sample, oldest entry first, with authors loaded. */
    @EntityGraph(attributePaths = "user")
    List<SampleOperation> findBySampleIdOrderByPerformedAt(UUID sampleId);
}
