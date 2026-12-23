package ua.nure.geopass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.nure.geopass.domain.StorageViolation;

public interface StorageViolationRepository extends JpaRepository<StorageViolation, UUID> {
    List<StorageViolation> findBySampleIdOrderByStartedAtDesc(UUID sampleId);
}

