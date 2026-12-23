package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** An entry of the sample operation journal. */
@Entity
@Table(name = "sample_operation")
@Getter
@Setter
public class SampleOperation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Sample sample;
    /** Null for operations performed by a device. */
    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser user;
    @Enumerated(EnumType.STRING)
    private OperationType type;
    private String note;
    private Instant performedAt = Instant.now();
}
