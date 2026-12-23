package ua.nure.geopass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.nure.geopass.domain.DataBackup;

public interface DataBackupRepository extends JpaRepository<DataBackup, UUID> { }

