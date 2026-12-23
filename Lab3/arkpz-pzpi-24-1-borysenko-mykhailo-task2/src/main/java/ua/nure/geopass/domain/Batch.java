package ua.nure.geopass.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** A batch of material with a fixed initial mass. */
@Entity
@Table(name = "batch")
@Getter
@Setter
public class Batch {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String code;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private OriginPlace originPlace;
    @Column(name = "initial_mass_g")
    private BigDecimal initialMassG;
    private BigDecimal lossTolerance;
    private LocalDate collectedOn;
}
