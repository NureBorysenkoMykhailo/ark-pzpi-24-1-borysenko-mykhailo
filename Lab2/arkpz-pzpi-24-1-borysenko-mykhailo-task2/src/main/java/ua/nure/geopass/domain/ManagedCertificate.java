package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "managed_certificate")
@Getter
@Setter
public class ManagedCertificate {
    @Id
    private UUID id;
    @Enumerated(EnumType.STRING)
    @Column(name = "certificate_type", nullable = false)
    private CertificateType certificateType;
    @Column(nullable = false, length = 512)
    private String subject;
    @Column(name = "serial_number", nullable = false, length = 128)
    private String serialNumber;
    @Column(name = "fingerprint_sha256", nullable = false, unique = true, length = 64)
    private String fingerprintSha256;
    @Column(name = "certificate_pem", nullable = false, columnDefinition = "text")
    private String certificatePem;
    @Column(name = "valid_from", nullable = false)
    private Instant validFrom;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "registered_by")
    private UUID registeredBy;
    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;
    @Column(name = "revoked_at")
    private Instant revokedAt;

    public enum CertificateType { SERVER, DEVICE }
}

