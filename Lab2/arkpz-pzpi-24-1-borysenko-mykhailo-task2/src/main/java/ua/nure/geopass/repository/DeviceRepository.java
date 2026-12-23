package ua.nure.geopass.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import ua.nure.geopass.domain.Device;

/** Data access for {@link Device}. */
public interface DeviceRepository extends JpaRepository<Device, UUID> {
    Optional<Device> findBySerialAndActiveTrue(String serial);
}
