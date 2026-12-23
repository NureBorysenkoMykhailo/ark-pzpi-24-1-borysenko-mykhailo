package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** A continuous storage-condition violation episode. */
@Entity
@Table(name = "storage_violation", uniqueConstraints =
        @UniqueConstraint(columnNames = {"sample_id", "dimension", "started_at"}))
@Getter
@Setter
public class StorageViolation {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Sample sample;
    @Enumerated(EnumType.STRING)
    private Dimension dimension;
    @Column(name = "started_at")
    private Instant startedAt;
    @Column(name = "ended_at")
    private Instant endedAt;
    @Column(name = "duration_seconds")
    private long durationSeconds;
    @Column(name = "minimum_value")
    private BigDecimal minimumValue;
    @Column(name = "maximum_value")
    private BigDecimal maximumValue;
    @Column(name = "created_at")
    private Instant createdAt;

    public enum Dimension { TEMPERATURE, HUMIDITY }
}

