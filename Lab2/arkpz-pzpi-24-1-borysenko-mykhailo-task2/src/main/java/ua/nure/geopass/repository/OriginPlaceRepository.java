package ua.nure.geopass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import ua.nure.geopass.domain.OriginPlace;

/** Data access for {@link OriginPlace}. */
public interface OriginPlaceRepository extends JpaRepository<OriginPlace, UUID> {

}
