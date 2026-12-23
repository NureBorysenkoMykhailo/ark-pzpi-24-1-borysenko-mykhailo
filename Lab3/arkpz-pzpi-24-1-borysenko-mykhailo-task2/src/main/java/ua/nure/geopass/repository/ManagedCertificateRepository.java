package ua.nure.geopass.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import ua.nure.geopass.domain.ManagedCertificate;

public interface ManagedCertificateRepository extends JpaRepository<ManagedCertificate, UUID> {
    Optional<ManagedCertificate> findByFingerprintSha256(String fingerprintSha256);
}

