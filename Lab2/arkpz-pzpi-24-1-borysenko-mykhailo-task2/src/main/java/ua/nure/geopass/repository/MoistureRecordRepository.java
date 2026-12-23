package ua.nure.geopass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.nure.geopass.domain.MoistureRecord;

public interface MoistureRecordRepository extends JpaRepository<MoistureRecord, UUID> {
    List<MoistureRecord> findBySampleIdOrderByRecordedAtDesc(UUID sampleId);
}

