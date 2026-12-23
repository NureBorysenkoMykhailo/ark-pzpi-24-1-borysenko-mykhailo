package ua.nure.geopass.service;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import ua.nure.geopass.error.ApiException;

class CertificateManagementServiceTest {
    @Test
    void rejectsPrivateKeyMaterialAndNonCertificatePem() {
        assertThrows(ApiException.class, () -> CertificateManagementService.parse(
                "-----BEGIN PRIVATE KEY-----\nabc\n-----END PRIVATE KEY-----"));
        assertThrows(ApiException.class, () -> CertificateManagementService.parse(
                "-----BEGIN CERTIFICATE-----\nnot-a-certificate\n-----END CERTIFICATE-----"));
    }
}

