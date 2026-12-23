package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** Curator-recorded wet and dry mass and derived moisture percentage. */
@Entity
@Table(name = "moisture_record")
@Getter
@Setter
public class MoistureRecord {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Sample sample;
    @Column(name = "wet_mass_g")
    private BigDecimal wetMassG;
    @Column(name = "dry_mass_g")
    private BigDecimal dryMassG;
    @Column(name = "moisture_pct")
    private BigDecimal moisturePct;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by")
    private AppUser recordedBy;
    @Column(name = "recorded_at")
    private Instant recordedAt;
}

