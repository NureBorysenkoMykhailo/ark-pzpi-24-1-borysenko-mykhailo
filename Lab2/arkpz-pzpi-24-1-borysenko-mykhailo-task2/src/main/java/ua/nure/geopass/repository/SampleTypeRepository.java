package ua.nure.geopass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import ua.nure.geopass.domain.SampleType;

/** Data access for {@link SampleType}. */
public interface SampleTypeRepository extends JpaRepository<SampleType, UUID> {

}
