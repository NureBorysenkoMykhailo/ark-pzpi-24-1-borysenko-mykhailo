package ua.nure.geopass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import ua.nure.geopass.domain.Batch;

/** Data access for {@link Batch}. */
public interface BatchRepository extends JpaRepository<Batch, UUID> {

}
