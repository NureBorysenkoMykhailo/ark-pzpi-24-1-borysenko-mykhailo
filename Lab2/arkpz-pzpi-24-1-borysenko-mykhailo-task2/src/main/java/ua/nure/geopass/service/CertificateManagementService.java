package ua.nure.geopass.service;

import java.security.MessageDigest;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.nure.geopass.domain.ManagedCertificate;
import ua.nure.geopass.dto.AdministrationDtos.CertificateRegistrationRequest;
import ua.nure.geopass.dto.AdministrationDtos.CertificateResponse;
import ua.nure.geopass.error.ApiException;
import ua.nure.geopass.repository.ManagedCertificateRepository;

@Service
@RequiredArgsConstructor
@Transactional
public class CertificateManagementService {
    private final ManagedCertificateRepository certificates;

    @Transactional(readOnly = true)
    public List<CertificateResponse> list() {
        return certificates.findAll().stream().map(CertificateResponse::from).toList();
    }

    public CertificateResponse register(CertificateRegistrationRequest request, UUID actorId) {
        ParsedCertificate parsed = parse(request.certificatePem());
        Instant now = Instant.now();
        if (parsed.certificate().getNotAfter().toInstant().isBefore(now)
                || parsed.certificate().getNotBefore().toInstant().isAfter(now)) {
            throw ApiException.badRequest("error.certificateValidity");
        }
        if (parsed.certificate().getSubjectX500Principal().getName().length() > 512
                || parsed.certificate().getSerialNumber().toString(16).length() > 128) {
            throw ApiException.badRequest("error.certificateInvalid");
        }
        if (certificates.findByFingerprintSha256(parsed.fingerprint()).isPresent()) {
            throw ApiException.conflict("error.certificateExists");
        }
        var entity = new ManagedCertificate();
        entity.setId(UUID.randomUUID());
        entity.setCertificateType(request.type());
        entity.setSubject(parsed.certificate().getSubjectX500Principal().getName());
        entity.setSerialNumber(parsed.certificate().getSerialNumber().toString(16));
        entity.setFingerprintSha256(parsed.fingerprint());
        entity.setCertificatePem(request.certificatePem());
        entity.setValidFrom(parsed.certificate().getNotBefore().toInstant());
        entity.setExpiresAt(parsed.certificate().getNotAfter().toInstant());
        entity.setRegisteredBy(actorId);
        entity.setRegisteredAt(Instant.now());
        return CertificateResponse.from(certificates.save(entity));
    }

    public CertificateResponse revoke(UUID id) {
        var certificate = certificates.findById(id).orElseThrow(ApiException::notFound);
        if (certificate.getRevokedAt() == null) {
            certificate.setRevokedAt(Instant.now());
        }
        return CertificateResponse.from(certificate);
    }

    static ParsedCertificate parse(String pem) {
        try {
            if (pem == null || pem.contains("PRIVATE KEY")
                    || pem.indexOf("-----BEGIN CERTIFICATE-----") != pem.lastIndexOf("-----BEGIN CERTIFICATE-----")) {
                throw ApiException.badRequest("error.certificateInvalid");
            }
            var factory = CertificateFactory.getInstance("X.509");
            X509Certificate certificate = (X509Certificate) factory.generateCertificate(
                    new java.io.ByteArrayInputStream(pem.getBytes(java.nio.charset.StandardCharsets.US_ASCII)));
            String fingerprint = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(certificate.getEncoded()));
            return new ParsedCertificate(certificate, fingerprint);
        } catch (Exception ex) {
            throw ApiException.badRequest("error.certificateInvalid");
        }
    }

    record ParsedCertificate(X509Certificate certificate, String fingerprint) { }
}


