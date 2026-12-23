package ua.nure.geopass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.nure.geopass.domain.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> { }

